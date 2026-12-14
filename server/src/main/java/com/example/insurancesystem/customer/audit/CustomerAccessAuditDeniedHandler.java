package com.example.insurancesystem.customer.audit;

import com.example.insurancesystem.customer.AdminCustomerController;
import com.example.insurancesystem.global.logging.RequestLoggingFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class CustomerAccessAuditDeniedHandler implements AccessDeniedHandler {
	private final RequestMatcher adminDetail = PathPatternRequestMatcher.withDefaults()
			.matcher(AdminCustomerController.DETAIL_PATH);
	private final AccessDeniedHandler defaultHandler = new AccessDeniedHandlerImpl();
	private final CustomerAccessAuditService auditService;

	public CustomerAccessAuditDeniedHandler(CustomerAccessAuditService auditService) {
		this.auditService = auditService;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
			throws IOException, ServletException {
		RequestMatcher.MatchResult match = adminDetail.matcher(request);
		if (match.isMatch()) {
			String actor = SecurityContextHolder.getContext().getAuthentication().getName();
			String requestId = (String) request.getAttribute(RequestLoggingFilter.REQUEST_ID);
			try {
				auditService.recordReadDenied(actor, parseCustomerId(match.getVariables().get("customerId")),
						requestId);
			} catch (DataAccessException auditFailure) {
				log.error("Customer detail denial audit could not be saved requestId={}", requestId, auditFailure);
			}
		}
		defaultHandler.handle(request, response, exception);
	}

	private static Long parseCustomerId(String customerId) {
		try {
			return Long.valueOf(customerId);
		} catch (NumberFormatException invalidId) {
			return null;
		}
	}
}
