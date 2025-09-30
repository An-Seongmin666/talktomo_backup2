package net.datasa.b1102.talktomo.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.datasa.b1102.talktomo.domain.entity.UserEntity;
import net.datasa.b1102.talktomo.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 사용자 인증 처리
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticatedUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String id) throws UsernameNotFoundException {
        log.info("로그인 시도 : {}", id);

        UserEntity userEntity = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("아이디 또는 비밀번호가 올바르지 않습니다."));

        if ("deleted".equals(userEntity.getState())) {
            log.info("로그인 시도 거부: {} 계정은 탈퇴 처리되었습니다.", id);
            throw new UsernameNotFoundException(id + " : 탈퇴한 회원입니다.");
        }

        if ("sleep".equals(userEntity.getState()) | "banned".equals(userEntity.getState())) {
            log.info("로그인 시도 거부: {} 계정은 휴면 또는 차단된 상태입니다.", id);
            throw new UsernameNotFoundException(id + " : 휴면 또는 차단된 회원입니다. 관리자에게 문의하세요.");
        }

        log.debug("조회정보 : {}", userEntity);

        // 인증정보 생성 (세션에 저장되는 정보)
        AuthenticatedUser user = AuthenticatedUser.builder()
                .id(userEntity.getUserId())
                .password(userEntity.getPassword())
                .name(userEntity.getName())
                .state(userEntity.getState())
                .userRole(userEntity.getUserRole())
                .build();

        return user;
    }
}
