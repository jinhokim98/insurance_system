package com.example.insurancesystem.manager;

import com.example.insurancesystem.global.security.SelectedManagerFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class SystemManagerSecurityConfig {
	@Bean
	SecurityFilterChain systemManagerSecurityFilterChain(HttpSecurity http, ManagerRepository managerRepository)
			throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
		String path = SystemManagerController.PATH;
		RequestMatcher update = paths.matcher(HttpMethod.PATCH, path + "/{managerId}");

		return http
				.securityMatchers(matchers -> matchers.requestMatchers(paths.matcher(path), paths.matcher(path + "/**")))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(paths.matcher(HttpMethod.GET, path), paths.matcher(HttpMethod.HEAD, path), update)
						.hasRole("SYSTEM_ADMIN")
						.anyRequest().denyAll())
				.csrf(csrf -> csrf.ignoringRequestMatchers(update))
				.addFilterBefore(new SelectedManagerFilter(managerRepository), AnonymousAuthenticationFilter.class)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.build();
	}
}
