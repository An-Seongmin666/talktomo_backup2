package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.domain.dto.AlarmDTO;
import net.datasa.b1102.talktomo.domain.dto.MailDTO;
import net.datasa.b1102.talktomo.domain.entity.MailEntity;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.MailRepository;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class MailService {

    private final MailRepository mailRepository;
    private final UserRepository userRepository;
    private final AlarmService alarmService;

    private static final byte KEPT = 0;
    private static final byte DELETED = 1;
    private static final byte READ = 2;         // 읽음 (상태값 2을 명시하는 상수 추가)

    // 받은 쪽지함 조회 (휴지통 제외)
    @Transactional(readOnly = true)
    public Page<MailDTO> getInbox(String userId, Pageable pageable) {
        return mailRepository.findInboxMessages(
                        userId, Arrays.asList(KEPT, READ), pageable)
                .map(this::entityToDto);
    }

    // 피드백 메시지 조회 (휴지통 제외)
    @Transactional(readOnly = true)
    public Page<MailDTO> getFeedbackMessages(String userId, Pageable pageable) {
        // ✅ [수정] Repository에 새로 추가한, 과거와 현재 피드백을 모두 찾는 강화된 메소드를 호출합니다.
        return mailRepository.findAllFeedbackMessages(
                        userId, Arrays.asList(KEPT, READ), pageable)
                .map(this::entityToDto);
    }

    // 보낸 쪽지함 조회 (휴지통 제외)
    @Transactional(readOnly = true)
    public Page<MailDTO> getSentBox(String userId, Pageable pageable) {
        return mailRepository.findBySenderUser_UserIdAndTypeAndStateSenderOrderByTimeSendDesc(
                        userId, "normal", KEPT, pageable)
                .map(this::entityToDto);
    }

    // 관리자 메시지 조회 (휴지통 제외)
    @Transactional(readOnly = true)
    public Page<MailDTO> getAdminMessages(String userId, Pageable pageable) {
        return mailRepository.findByReceiverUser_UserIdAndTypeAndStateReceiverInOrderByTimeSendDesc(
                        userId, "admin", Arrays.asList(KEPT), pageable)
                .map(this::entityToDto);
    }

    @Transactional(readOnly = true)
    @Cacheable("unreadMailCount")
    public long getUnreadMailCount(String userId) {
        return mailRepository.countByReceiverUser_UserIdAndStateReceiverAndTimeReadIsNull(userId, KEPT);
    }


    @CacheEvict(value = "unreadMailCount", key = "#userId")
    public Optional<MailDTO> readMessage(Integer mailId, String userId) {
        return mailRepository.findById(mailId)
                .map(mail -> {
                    if (!mail.getReceiverUser().getUserId().equals(userId) && !mail.getSenderUser().getUserId().equals(userId)) {
                        throw new SecurityException("쪽지를 읽을 권한이 없습니다.");
                    }
                    if (mail.getReceiverUser().getUserId().equals(userId) && mail.getTimeRead() == null) {
                        mail.setTimeRead(LocalDateTime.now());
                    }
                    return entityToDto(mail);
                });
    }

    @CacheEvict(value = "unreadMailCount", key = "#mailDTO.receiver")
    public void sendMail(MailDTO mailDTO, String senderId) {
        UserEntity sender = userRepository.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("발신자를 찾을 수 없습니다: " + senderId));
        UserEntity receiver = userRepository.findById(mailDTO.getReceiver())
                .orElseThrow(() -> new IllegalArgumentException("수신자를 찾을 수 없습니다: " + mailDTO.getReceiver()));

        String mailType = mailDTO.getType();

        if (!StringUtils.hasText(mailType)) {
            if ("admin".equals(sender.getUserRole())) {
                mailType = "admin";
            } else if (mailDTO.getTitle() != null && mailDTO.getTitle().startsWith("[수업 피드백]")) {
                mailType = "feedback";
            } else {
                mailType = "normal";
            }
        }

        MailEntity mailEntity = MailEntity.builder()
                .senderUser(sender)
                .receiverUser(receiver)
                .type(mailType)
                .title(mailDTO.getTitle())
                .content(mailDTO.getContent())
                .build();

        mailRepository.save(mailEntity);

        AlarmDTO alarm = AlarmDTO.builder()
                .message("'" + sender.getName() + "'님으로부터 새로운 쪽지가 도착했습니다.")
                .type("INFO")
                .url("/mail")
                .build();
        alarmService.send(receiver.getUserId(), alarm);
    }

    public void deleteAllMailRelatedToUser(String userId) {
        mailRepository.deleteAllBySenderUser_UserId(userId);
        mailRepository.deleteAllByReceiverUser_UserId(userId);
    }

    public void deleteMail(Integer mailId, String userId) {
        MailEntity mail = mailRepository.findById(mailId).orElseThrow(() -> new IllegalArgumentException("존재하지 않는 쪽지 ID입니다."));

        if (mail.getReceiverUser().getUserId().equals(userId)) {
            mail.setStateReceiver(DELETED);
        } else if (mail.getSenderUser().getUserId().equals(userId)) {
            mail.setStateSender(DELETED);
        } else {
            throw new SecurityException("해당 쪽지를 삭제할 권한이 없습니다.");
        }

        if (mail.getStateSender() == DELETED && mail.getStateReceiver() == DELETED) {
            mailRepository.delete(mail);
        }
    }

    public void deleteMailBatch(List<Integer> mailIds, String userId) {
        List<MailEntity> mails = mailRepository.findAllById(mailIds);
        List<MailEntity> mailsToFinalDelete = new java.util.ArrayList<>();

        for (MailEntity mail : mails) {
            if (mail.getReceiverUser().getUserId().equals(userId)) {
                mail.setStateReceiver(DELETED);
            } else if (mail.getSenderUser().getUserId().equals(userId)) {
                mail.setStateSender(DELETED);
            }

            if (mail.getStateSender() == DELETED && mail.getStateReceiver() == DELETED) {
                mailsToFinalDelete.add(mail);
            }
        }

        if (!mailsToFinalDelete.isEmpty()) {
            mailRepository.deleteAllInBatch(mailsToFinalDelete);
        }
    }

    private MailDTO entityToDto(MailEntity entity) {
        return MailDTO.builder()
                .mail_id(entity.getMailId())
                .sender(entity.getSenderUser().getUserId())
                .receiver(entity.getReceiverUser().getUserId())
                .senderName(entity.getSenderUser().getName())
                .receiverName(entity.getReceiverUser().getName())
                .type(entity.getType())
                .title(entity.getTitle())
                .content(entity.getContent())
                .time_send(entity.getTimeSend())
                .time_read(entity.getTimeRead())
                .state_sender(entity.getStateSender())
                .state_receiver(entity.getStateReceiver())
                .build();
    }
}