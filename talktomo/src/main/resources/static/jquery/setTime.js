let url;

// 현재 시각(합칠 때 시작 시간 + 1시간으로 변경 필요)
let endTime;

document.addEventListener("DOMContentLoaded", () => {
    userDiv = document.getElementById('lessonData');
    lessonTime = new Date(userDiv.dataset.lessonTime);
    lessonTime.setHours(lessonTime.getHours() + 1); // 수업 시작 시간 + 1시간
    endTime = lessonTime.getTime();
});

// 1초마다 남은 시간 계산 및 표시
const countdown = setInterval(function(){
    const now = new Date().getTime();
    const diff = Math.max(0, endTime - now);
    const seconds = Math.floor(diff / 1000) % 60;
    const minutes = Math.floor(diff / 1000 / 60);

    document.getElementById("timer").innerText = `남은 시간: ${minutes}분 ${seconds}초`;

    // 수업 종료 5분 전 알람
    if(minutes === 5 && seconds === 0){
        showAlarm("수업 종료 5분 전");
    }
    // 남은 시간 0이하 타이머 종료

    if(diff <= 0){
        clearInterval(countdown);
        // 타이머 종료 시 수행할 작업
        const PathConstants = {
              REVIEW_WRITE: "review/write/{slotId}"
            };
        url = PathConstants.REVIEW_WRITE.replace("{slotId}", roomId);

        console.log(roomId);
        fetch('/endCall', {
            method: 'POST',
            headers: {'Content-Type': 'application/json' },
            body: JSON.stringify({ slotId: roomId })
        }).then(() => {
            window.location.href = url;
        });
    }
}, 1000);


document.getElementById("tempEndBtn").addEventListener("click", function() {


    const PathConstants = {
                  REVIEW_WRITE: "review/write/{slotId}"
                };
            url = PathConstants.REVIEW_WRITE.replace("{slotId}", roomId);

    fetch('/endCall', {
                method: 'POST',
                headers: {'Content-Type': 'application/json' },
                body: JSON.stringify({ slotId: roomId })
            }).then(() => {
                window.location.href = url;
            });
});
// 토스트 알람 표시
// 수업 종료 알람
function showAlarm(message, type = "info") {
  const toast = document.createElement('div');
  const iconMap = {
    info: 'fas fa-info-circle',
    success: 'fas fa-check-circle',
    error: 'fas fa-exclamation-triangle',
  };

  const bgMap = {
    info: 'bg-blue-600',
    success: 'bg-green-600',
    error: 'bg-red-600',
  };

  toast.className = `
    flex items-center space-x-3 text-white px-4 py-3 rounded-lg shadow-xl
    ${bgMap[type] || 'bg-blue-600'} animate-fade-in-out
    max-w-sm w-full
  `;

  toast.innerHTML = `
    <i class="${iconMap[type] || iconMap.info} text-lg"></i>
    <span class="font-semibold text-sm">${message}</span>
  `;

  document.getElementById('toastContainer').appendChild(toast);

  setTimeout(() => {
    toast.classList.add('opacity-0');
    setTimeout(() => toast.remove(), 300);
  }, 3000);
}

//PathConstants.REVIEW_WRITE 리뷰 페이지
//review/write/{slotId}