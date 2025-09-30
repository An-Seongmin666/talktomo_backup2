package net.datasa.b1102.talktomo.security;

import net.datasa.b1102.talktomo.PathConstants;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 시큐리티 환경설정
 */
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    private static final String[] PUBLIC_URLS = {
            "/"                     //root
            , "/test"               //테스트 경로
            , "/images/**"          //이미지 경로
            , "/css/**"             //CSS 파일들
            , "/js/**"              //JavaSCript 파일들
            , "/jquery/**"         //jQuery 폴더 내의 파일
            , "/signaling/**"      //SockJS 연결 및 STOMP 위한 설정
            , "/login"
            , "/slots"              //스케줄 경로
    };

    @Bean
    protected SecurityFilterChain config(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(author -> author
                        .requestMatchers("/join/**").anonymous()
                        .requestMatchers(PathConstants.TUTOR_SEARCH).hasAuthority("student")
                        .requestMatchers(PUBLIC_URLS).permitAll()
                        .requestMatchers("/leave/**").authenticated()
                        .anyRequest().authenticated()
                )
                .httpBasic(Customizer.withDefaults())
                .formLogin(formLogin -> formLogin
                        .loginPage("/login")
                        .usernameParameter("id")
                        .passwordParameter("password")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/")
                );

        http
                .cors(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable);
        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder getPasswordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
