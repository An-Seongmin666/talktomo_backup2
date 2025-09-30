package net.datasa.b1102.talktomo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableCaching // asm0918추가 캐시 기능 활성화
@EnableJpaAuditing // 저장, 수정 시간 처리 Annotation
@SpringBootApplication
public class TalktomoApplication {

	public static void main(String[] args) {
		SpringApplication.run(TalktomoApplication.class, args);
	}

}
