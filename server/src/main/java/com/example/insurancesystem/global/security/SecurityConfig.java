package com.example.insurancesystem.global.security;

import com.example.insurancesystem.customer.AdminCustomerController;
import com.example.insurancesystem.customer.audit.CustomerAccessAuditDeniedHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
public class SecurityConfig {
	@Bean
	SecurityFilterChain customerDetailSecurityFilterChain(
			HttpSecurity http, CustomerAccessAuditDeniedHandler deniedHandler
	) throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();

		return http
				.securityMatchers(matchers -> matchers.requestMatchers(
						paths.matcher(HttpMethod.GET, AdminCustomerController.DETAIL_PATH),
						paths.matcher(HttpMethod.HEAD, AdminCustomerController.DETAIL_PATH)
				))
				.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("REVIEWER"))
				.exceptionHandling(errors -> errors.accessDeniedHandler(deniedHandler))
				.httpBasic(Customizer.withDefaults())
				.sessionManagement(session ->
						session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return PasswordEncoderFactories.createDelegatingPasswordEncoder();
	}

	@Bean
	InMemoryUserDetailsManager users(PasswordEncoder passwordEncoder) {
		UserDetails support = User.withUsername("support")
				.password(passwordEncoder.encode("support-local"))
				.roles("SUPPORT")
				.build();

		UserDetails reviewer = User.withUsername("reviewer")
				.password(passwordEncoder.encode("reviewer-local"))
				.roles("REVIEWER")
				.build();

		UserDetails auditor = User.withUsername("auditor")
				.password(passwordEncoder.encode("auditor-local"))
				.roles("AUDITOR")
				.build();

		return new InMemoryUserDetailsManager(support, reviewer, auditor);
	}
}
