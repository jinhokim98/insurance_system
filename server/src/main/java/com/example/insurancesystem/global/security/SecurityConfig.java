package com.example.insurancesystem.global.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {
	@Bean
	SecurityFilterChain customerDetailSecurityFilterChain(HttpSecurity http) throws Exception {
		var paths = PathPatternRequestMatcher.withDefaults();

		return http.
				securityMatchers(matchers -> matchers.requestMatchers(
						paths.matcher(HttpMethod.GET, "/api/customer/{id}"),
						paths.matcher(HttpMethod.HEAD, "/api/customer/{id}")
				))
				.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("REVIEWER"))
				.httpBasic(Customizer.withDefaults())
				.sessionManagement(session ->
						session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		// 테스트 계정을 만들 때 비밀번호를 해시하고 요청이 들어오면 입력 비밀번확 해시와 일치하는지 확인하는데 사용됨
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	@Bean
	InMemoryUserDetailsManager users(PasswordEncoder passwordEncoder) {
		// 계정 두 개 메모리에 등록
		var support = User.withUsername("support")
				.password(passwordEncoder.encode("support-local"))
				.roles("SUPPORT")
				.build();

		var reviewer = User.withUsername("reviewer")
				.password(passwordEncoder.encode("reviewer-local"))
				.roles("REVIEWER")
				.build();

		return new InMemoryUserDetailsManager(support, reviewer);
	}
}
