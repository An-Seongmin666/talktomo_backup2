package net.datasa.b1102.talktomo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.dto.AlarmDTO;
import net.datasa.b1102.talktomo.domain.entity.AlarmEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.AlarmRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlarmService {

    private final ConcurrentHashMap<String, SseEmitter> emitterMap = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AlarmRepository alarmRepository;
    private final UserRepository userRepository;

    public SseEmitter subscribe(String userId) {
        SseEmitter emitter = new SseEmitter(3600L * 1000);
        emitterMap.put(userId, emitter);
        log.info("{} 님이 알람을 구독했습니다.", userId);

        emitter.onCompletion(() -> emitterMap.remove(userId));
        emitter.onTimeout(() -> emitterMap.remove(userId));

        try {
            emitter.send(SseEmitter.event().name("connect").data("Connection successful"));
        } catch (IOException e) {
            log.error("연결 확인 메시지 전송 실패: {}", e.getMessage());
        }
        return emitter;
    }

    @Transactional
    public void send(String userId, AlarmDTO alarmDTO) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("알람 수신자를 찾을 수 없습니다: " + userId));

        // 1. DTO를 Entity로 변환하여 데이터베이스에 저장
        AlarmEntity alarm = AlarmEntity.builder()
                .user(user)
                .message(alarmDTO.getMessage())
                .type(alarmDTO.getType())
                .url(alarmDTO.getUrl())
                .isRead(false)
                .build();
        alarmRepository.save(alarm);

        // 2. 사용자가 온라인 상태이면 실시간으로 SSE 전송
        SseEmitter emitter = emitterMap.get(userId);
        if (emitter != null) {
            try {
                // ✅ [수정] 프론트엔드로 보낼 DTO의 URL을 '읽음 처리' 경로로 변경합니다.
                AlarmDTO dtoForClient = AlarmDTO.builder()
                        .message(alarm.getMessage())
                        .type(alarm.getType())
                        .url("/alarms/read/" + alarm.getAlarmId())
                        .build();

                String jsonMessage = objectMapper.writeValueAsString(dtoForClient);
                emitter.send(SseEmitter.event().name("alarm").data(jsonMessage));
            } catch (IOException e) {
                emitterMap.remove(userId);
            }
        }
    }

    @Transactional
    public List<AlarmDTO> getUnreadAlarmsAndMarkAsRead(String userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow();
        List<AlarmEntity> alarms = alarmRepository.findByUserAndIsReadFalseOrderByCreatedAtAsc(user);

        // Entity 리스트를 DTO 리스트로 변환
        List<AlarmDTO> alarmDTOs = alarms.stream()
                .map(alarm -> AlarmDTO.builder()
                        .message(alarm.getMessage())
                        .type(alarm.getType())
                        .url(alarm.getUrl())
                        .build())
                .collect(Collectors.toList());

        // 가져온 알람들을 '읽음'으로 상태 변경
        alarms.forEach(alarm -> alarm.setRead(true));
        alarmRepository.saveAll(alarms);

        return alarmDTOs;
    }

    /**
     * ✅ [신규] 특정 알람을 '읽음'으로 처리하고, 원래 이동해야 할 URL을 반환합니다.
     */
    @Transactional
    public String markAsReadAndGetUrl(Integer alarmId) {
        AlarmEntity alarm = alarmRepository.findById(alarmId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 알람 ID입니다: " + alarmId));

        alarm.setRead(true);
        alarmRepository.save(alarm);

        return alarm.getUrl(); // DB에 저장된 원래 목적지 URL 반환
    }

    /**
     * ✅ [신규] 특정 사용자의 모든 알람 기록을 조회하는 메소드
     */
    @Transactional(readOnly = true)
    public List<AlarmEntity> getAllAlarms(String userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다: " + userId));
        return alarmRepository.findByUserOrderByCreatedAtDesc(user);
    }
}