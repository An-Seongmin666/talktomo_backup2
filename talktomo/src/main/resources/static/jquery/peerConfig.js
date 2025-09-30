// =======================
// DOM / 상태 변수
// =======================
let localStreamElement = document.querySelector('#localStream');
const myKey = Math.random().toString(36).substring(2, 11);
let webcamStream;                   // 기존 웹캠 스트림
let screenStream;                   // 화면 공유 스트림
let pcListMap = new Map();
let otherKeyList = [];
let pendingCandidatesMap = new Map();
window.stompClient = null;
let isConnected = false;

let isMuted = true;    // 마이크 상태
let camOff = true;     // 비디오 상태
let isSharing = false; // 화면 공유 상태

// ⚠️ 37초 끊김 현상 방지를 위한 타이머 맵 추가
let disconnectedTimerMap = new Map();

// =======================
// 1️⃣ 카메라/마이크 접근 (수정 없음)
// =======================
const startCam = async () => {
    try {
        webcamStream = await navigator.mediaDevices.getUserMedia({ audio:true, video:true });

        // 초기 상태: 마이크/비디오 off
        webcamStream.getAudioTracks().forEach(track => track.enabled = false);
        webcamStream.getVideoTracks().forEach(track => track.enabled = false);

        localStreamElement.srcObject = webcamStream;
        localStreamElement.autoplay = true;
        localStreamElement.muted = true;

        // 기존 PeerConnection에 트랙 추가
        pcListMap.forEach((pc) => {
            webcamStream.getTracks().forEach(track => pc.addTrack(track, webcamStream));
            sendOffer(pc, [...pcListMap].find(([k,v])=>v===pc)[0]);
        });
    } catch(err) {
        console.error(err);
    }
};

// =======================
// 2️⃣ 화면 공유 (수정 없음)
// =======================
const shareScreen = async () => {
    try {
        const screenStreamLocal = await navigator.mediaDevices.getDisplayMedia({ video:true, audio:false });
        screenStream = screenStreamLocal;
        localStreamElement.srcObject = screenStream;

        const screenTrack = screenStream.getVideoTracks()[0];

        // 각 PeerConnection에 화면 공유 트랙 적용
        pcListMap.forEach(async (pc, key) => {
            const videoSender = pc.getSenders().find(s => s.track && s.track.kind === 'video');
            if (videoSender) {
                await videoSender.replaceTrack(screenTrack);
            } else {
                pc.addTrack(screenTrack, screenStream);
            }

            // 재협상
            const offer = await pc.createOffer();
            await pc.setLocalDescription(offer);
            stompClient.send(`/app/peer/offer/${key}/${roomId}`, {}, JSON.stringify({
                key: myKey,
                body: offer
            }));
        });

        isSharing = true;

        // 화면 공유 종료 시
        screenTrack.onended = () => stopScreenShare();

    } catch(err) {
        console.error("Screen share error:", err);
    }
};

const stopScreenShare = () => {
    if(screenStream){
        screenStream.getTracks().forEach(track => track.stop());
        screenStream = null;
    }
    localStreamElement.srcObject = webcamStream;
    isSharing = false;

    pcListMap.forEach(async (pc, key) => {
        const videoSender = pc.getSenders().find(s => s.track && s.track.kind === 'video');
        const camTrack = webcamStream.getVideoTracks()[0];
        if(videoSender && camTrack){
            await videoSender.replaceTrack(camTrack);

            const offer = await pc.createOffer();
            await pc.setLocalDescription(offer);
            stompClient.send(`/app/peer/offer/${key}/${roomId}`, {}, JSON.stringify({
                key: myKey,
                body: offer
            }));
        }
    });
};

// =======================
// 3️⃣ PeerConnection 생성
// =======================
const createPeerConnection = (otherKey) => {
    const pc = new RTCPeerConnection({
        iceServers: [
            {
                urls: [
                    "turn:34.133.102.19:3478?transport=tcp",
                    "turns:34.133.102.19:5349?transport=tcp"
                ],
                username: "talktomo@talktomortc.ddns.net",
                credential: "12345"
            }
        ]
    });

    // ICE 후보 전송
    pc.addEventListener('icecandidate', event => {
        if(event.candidate){
            stompClient.send(`/app/peer/iceCandidate/${otherKey}/${roomId}`, {}, JSON.stringify({
                key: myKey,
                body: event.candidate
            }));
        }
    });

    // 트랙 수신
    pc.addEventListener('track', event => {
        let videoEl = document.getElementById(otherKey);
        if(!videoEl){
            videoEl = document.createElement('video');
            videoEl.id = otherKey;
            videoEl.autoplay = true;
            videoEl.playsInline = true;
            videoEl.controls = true;
            document.getElementById('remoteStreamDiv').appendChild(videoEl);
        }
        videoEl.srcObject = event.streams[0];
        isConnected = true;
    });

    // 로컬 트랙 추가
    const localStream = isSharing && screenStream ? screenStream : webcamStream;
    if(localStream){
        const videoTrack = localStream.getVideoTracks()[0];
        const audioTrack = webcamStream?.getAudioTracks()[0];

        if(videoTrack) pc.addTrack(videoTrack, localStream);
        if(audioTrack) pc.addTrack(audioTrack, webcamStream);
    }

    // ⚠️ [수정된 부분] 연결 상태 모니터링: disconnected 상태를 5초 지연 처리
    const handleState = () => {
        const currentState = pc.iceConnectionState;

        if (currentState === 'disconnected') {
            // disconnected 상태가 되면 5초 타이머를 시작하여 일시적인 끊김을 무시
            if (!disconnectedTimerMap.has(otherKey)) {
                console.warn(`[${otherKey}] Peer disconnected. Starting 5s reconnect timer.`);

                const timerId = setTimeout(() => {
                    // 5초 후에도 여전히 disconnected 또는 failed 상태라면 재연결 (ICE Restart)
                    if (pc.iceConnectionState === 'disconnected' || pc.iceConnectionState === 'failed') {
                        console.error(`[${otherKey}] 5s timer expired. Forcing ICE Restart.`);

                        // 기존 연결 종료 및 Map에서 제거
                        pc.close();
                        pcListMap.delete(otherKey);

                        // 새로운 PeerConnection 생성 및 Offer 전송
                        const newPc = createPeerConnection(otherKey);
                        pcListMap.set(otherKey, newPc);
                        sendOffer(newPc, otherKey);
                    }
                    disconnectedTimerMap.delete(otherKey); // 타이머 맵에서 제거
                }, 5000); // 5초 (5000ms) 대기

                disconnectedTimerMap.set(otherKey, timerId);
            }
        } else if (currentState === 'connected') {
            // 연결이 복구되면 타이머 제거
            if (disconnectedTimerMap.has(otherKey)) {
                clearTimeout(disconnectedTimerMap.get(otherKey));
                disconnectedTimerMap.delete(otherKey);
                console.log(`[${otherKey}] Connection recovered. Timer cleared.`);
            }
        } else if (currentState === 'failed') {
            // failed 상태는 즉시 연결 종료 및 재연결
            console.error(`[${otherKey}] Peer failed. Forcing immediate ICE Restart.`);

            pc.close();
            pcListMap.delete(otherKey);
            disconnectedTimerMap.delete(otherKey);

            const newPc = createPeerConnection(otherKey);
            pcListMap.set(otherKey, newPc);
            sendOffer(newPc, otherKey);
        }
    };
    pc.addEventListener('iceconnectionstatechange', handleState);

    return pc;
};

// =======================
// 4️⃣ Offer / Answer / ICE (수정 없음)
// =======================
const sendOffer = (pc, otherKey) => {
    pc.createOffer().then(offer => pc.setLocalDescription(offer).then(() => {
        stompClient.send(`/app/peer/offer/${otherKey}/${roomId}`, {}, JSON.stringify({ key: myKey, body: offer }));
    })).catch(console.error);
};

const sendAnswer = (pc, otherKey) => {
    pc.createAnswer().then(answer => pc.setLocalDescription(answer).then(() => {
        stompClient.send(`/app/peer/answer/${otherKey}/${roomId}`, {}, JSON.stringify({ key: myKey, body: answer }));
    })).catch(console.error);
};

const handleIceCandidate = (pc, candidate) => {
    if(pc.remoteDescription){
        pc.addIceCandidate(new RTCIceCandidate(candidate)).catch(console.error);
    } else {
        if(!pendingCandidatesMap.has(pc)) pendingCandidatesMap.set(pc, []);
        pendingCandidatesMap.get(pc).push(candidate);
    }
};

const flushPendingCandidates = (pc) => {
    if(!pendingCandidatesMap.has(pc)) return;
    pendingCandidatesMap.get(pc).forEach(c => pc.addIceCandidate(new RTCIceCandidate(c)).catch(console.error));
    pendingCandidatesMap.delete(pc);
};

// =======================
// 5️⃣ WebSocket(STOMP) 연결
// =======================
const connectSocket = async () => {
    const socket = new SockJS('https://talktomortc.ddns.net/signaling');
    stompClient = Stomp.over(socket);
    stompClient.debug = null;

    stompClient.connect({}, () => {
        console.log('connected to server', socket.url);

        // ICE (수정 없음)
        stompClient.subscribe(`/topic/peer/iceCandidate/${myKey}/${roomId}`, msg => {
            const { key, body } = JSON.parse(msg.body);
            const pc = pcListMap.get(key);
            if(pc) handleIceCandidate(pc, body);
        });

        // ⚠️ [수정된 부분] Offer 수신: Offer Glare 처리 로직 추가
        stompClient.subscribe(`/topic/peer/offer/${myKey}/${roomId}`, msg => {
            const { key, body } = JSON.parse(msg.body);
            let pc = pcListMap.get(key);
            const offer = new RTCSessionDescription(body);

            if (!pc) {
                pc = createPeerConnection(key);
                pcListMap.set(key, pc);
            }

            // Offer Glare (협상 충돌) 처리
            const isCollision = pc.signalingState === 'have-local-offer';

            // 충돌 상태이고, 나의 키가 상대방 키보다 클 경우 (내가 이전에 보낸 Offer를 무시하고 상대방의 Answer를 기다려야 함)
            if (isCollision && myKey > key) {
                console.warn(`[${key}] Offer Glare: My key is higher. Ignoring incoming Offer.`);
                return;
            }

            pc.setRemoteDescription(offer)
              .then(() => {
                  flushPendingCandidates(pc);
                  sendAnswer(pc, key);
              })
              .catch(err => {
                  if (err.name === 'InvalidStateError') {
                       console.error(`[${key}] InvalidStateError on Offer, forcing ICE Restart.`);

                       // Offer Glare 상황에서 InvalidStateError가 발생하면 PC를 닫고 재연결 시도
                       pc.close();
                       pcListMap.delete(key);

                       const newPc = createPeerConnection(key);
                       pcListMap.set(key, newPc);

                       // 새로운 PC로 Offer 수신 처리 재시도
                       newPc.setRemoteDescription(offer)
                           .then(() => { flushPendingCandidates(newPc); sendAnswer(newPc, key); })
                           .catch(console.error);
                  } else {
                       console.error(err);
                  }
              });
        });

        // ⚠️ [수정된 부분] Answer 수신: stable 상태에서 Answer를 받으면 무시
        stompClient.subscribe(`/topic/peer/answer/${myKey}/${roomId}`, msg => {
            const { key, body } = JSON.parse(msg.body);
            const pc = pcListMap.get(key);

            if(pc) {
                // 이미 협상이 완료된 stable 상태에서 Answer를 받으면 무시 (InvalidStateError 방지)
                if (pc.signalingState === 'stable') {
                    console.warn(`[${key}] Received Answer in stable state. Ignoring Answer.`);
                    return;
                }

                pc.setRemoteDescription(new RTCSessionDescription(body))
                  .then(() => flushPendingCandidates(pc))
                  .catch(err => {
                      if (err.name === 'InvalidStateError' && err.message.includes('stable')) {
                           console.warn(`[${key}] InvalidStateError on Answer, likely simultaneous Offer collision. Ignoring.`);
                      } else {
                           console.error(err);
                      }
                  });
            }
        });

        // 새로운 참가자 키 (수정 없음)
        stompClient.subscribe(`/topic/send/key`, msg => {
            const key = JSON.parse(msg.body);
            if(key !== myKey && !otherKeyList.includes(key)){
                otherKeyList.push(key);
                const pc = createPeerConnection(key);
                pcListMap.set(key, pc);
                if(myKey < key) sendOffer(pc, key);
            }
        });

        // 내 키 요청 (수정 없음)
        stompClient.subscribe(`/topic/call/key`, () => {
            stompClient.send(`/app/send/key`, {}, JSON.stringify(myKey));
        });
    });
};

// =======================
// 6️⃣ UI 버튼 이벤트 (수정 없음)
// =======================
document.addEventListener('DOMContentLoaded', async () => {
    try{
        await startCam();
        await connectSocket();

        // 다른 키 반복 확인
        let start = setInterval(() => {
            if(!isConnected){ startStream(); }
            else{ clearInterval(start); }
        }, 2000);

    } catch(err){
        console.error("페이지 로딩 실패:", err);
    }
});

// 스트림 시작
function startStream(){
    stompClient.send(`/app/call/key`, {}, {});
    setTimeout(() =>{
        otherKeyList.forEach((key)=>{
            if(!pcListMap.has(key)){
                pcListMap.set(key, createPeerConnection(key));
                sendOffer(pcListMap.get(key), key);
            }
        });
    }, 1000);
}

// 마이크 토글
document.getElementById('micBtn')?.addEventListener('click', ()=>{
    if(!webcamStream) return;
    isMuted = !isMuted;
    webcamStream.getAudioTracks().forEach(track => track.enabled = !isMuted);

    const micIcon = document.querySelector('#micBtn i');
    if(micIcon){
        micIcon.classList.toggle('fa-microphone', !isMuted);
        micIcon.classList.toggle('fa-microphone-slash', isMuted);
    }
});

// 비디오 토글
document.getElementById('vidBtn')?.addEventListener('click', ()=>{
    if(!webcamStream || isSharing) return;
    camOff = !camOff;
    const camTrack = webcamStream.getVideoTracks()[0];
    camTrack.enabled = !camOff;

    const vidIcon = document.querySelector('#vidBtn i');
    if(vidIcon){
        vidIcon.classList.toggle('fa-video', !camOff);
        vidIcon.classList.toggle('fa-video-slash', camOff);
    }
});

// 화면 공유 버튼
document.getElementById('shareScreenBtn')?.addEventListener('click', ()=>{
    if(!isSharing) shareScreen();
    else stopScreenShare();
});