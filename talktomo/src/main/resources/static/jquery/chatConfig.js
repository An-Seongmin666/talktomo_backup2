let userDiv;
let userName;
let stompClient;
window.roomId;  // 데이터 베이스에서 받아와야 할 부분 // slotId로 변경 필요

document.addEventListener("DOMContentLoaded", () => {
    userDiv = document.getElementById('lessonData');
    userName = userDiv.dataset.username;
    window.roomId = userDiv.dataset.slotId;
    connect(); // 페이지 로드시 연결
});

function connect() {
    const socket = new SockJS('https://talktomortc.ddns.net/signaling');
    stompClient = Stomp.over(socket);

    stompClient.connect({}, function(frame){
        console.log("연결 완료");
        waitForOpen(stompClient.ws, subscribeAndSendJoin); // WebSocket OPEN 확인 후 실행
    }, function(error){
        console.error("연결 실패:", error);
        // 재연결
        setTimeout(connect, 3000);
    });
}

// WebSocket readyState 확인 후 콜백 실행
function waitForOpen(socket, callback){
    if(socket.readyState === SockJS.OPEN){
        callback();
    } else {
        setTimeout(() => waitForOpen(socket, callback), 50);
    }
}

function subscribeAndSendJoin() {
    if(!roomId) {
        console.error("roomId가 설정되지 않았습니다.");
        return;
    }

    // 구독 경로로 메시지 수신 대기
    stompClient.subscribe(`/topic/chat/${roomId}`, function(message){
        const chat = JSON.parse(message.body);
        // 수신 받은 메시지 타입에 따른 처리
        if(chat.type === "JOIN" && chat.sender_user_id !== userName){
            sortMessages("알림", chat.sender_user_id + " 님이 채팅방에 입장하였습니다.");
        } else if(chat.type === "CHAT" && chat.sender_user_id !== userName){
            sortMessages(chat.sender_user_id, chat.content);
        } else if(chat.type === "JOIN_VIDEO" && chat.sender_user_id !== userName){
            sortMessages("알림_비디오", chat.sender_user_id + " 님과 연결되었습니다.");
        }
    });

    // JOIN 메시지 전송
    safeSend(`/app/chat.send/${roomId}`, {
        sender_user_id: userName,
        type: "JOIN"
    });
}

// send 시 readyState 확인 + 재시도
function safeSend(destination, message){
    if(stompClient.ws.readyState === SockJS.OPEN){
        stompClient.send(destination, {}, JSON.stringify(message));
    } else {
        setTimeout(() => safeSend(destination, message), 100);
    }
}

// 일반 메시지 전송
function sendMessage() {
    const content = document.getElementById('message').value;
    if(!content.trim()) return;

    const message = {
        sender_user_id: userName,
        content: content,
        slot_id: roomId,
        type: 'CHAT'
    };

    safeSend(`/app/chat.send/${roomId}`, message);
    sortMessages(message.sender_user_id, content);
    document.getElementById('message').value = "";
}

// 채팅 DOM에 추가
function sortMessages(sender, content){
    const chatLog = document.getElementById('chatLog');
    const newMsg = document.createElement('p');

    if(sender === "알림"){
        newMsg.className = `bg-gray-300 text-black p-2 rounded-lg text-center`;
        newMsg.innerHTML = content + "<br>";
    } else if(sender === "알림_비디오"){
        newMsg.className = `bg-gray-300 text-black p-2 rounded-lg text-center`;
        newMsg.innerHTML = content + "<br>";
        document.getElementById('otherName').innerText = content.substring(0, content.indexOf(" 님"));
    }
     else if(sender === userName){
        newMsg.className = `bg-pink-600 p-2 rounded-lg self-end`;
        newMsg.innerHTML = `나 : ${content}<br>`;
    } else {
        newMsg.className = `bg-pink-600 p-2 rounded-lg self-start`;
        newMsg.innerHTML = `${sender} : ${content}<br>`;
    }

    chatLog.appendChild(newMsg);
    chatLog.scrollTop = chatLog.scrollHeight;
}

// 버튼 & 엔터 이벤트
document.getElementById('sendBtn').addEventListener('click', sendMessage);
document.getElementById('message').addEventListener('keydown', function(event) {
    if(event.key === 'Enter' && !event.shiftKey){
        event.preventDefault();
        sendMessage();
    }
});
