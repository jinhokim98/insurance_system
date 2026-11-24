package com.example.insurancesystem.dailyclosing;

import com.example.insurancesystem.dailyclosing.dto.DailyClosingResult;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/daily-closings")
public class DailyClosingController {

	private final DailyClosingService dailyClosingService;

	public DailyClosingController(DailyClosingService dailyClosingService) {
		this.dailyClosingService = dailyClosingService;
	}

	@PostMapping("/{businessDate}")
	public ResponseEntity<DailyClosingResult> close(
			@PathVariable
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate businessDate
	) {
		return ResponseEntity.ok(dailyClosingService.close(businessDate));
	}

	@GetMapping("/{businessDate}")
	public ResponseEntity<DailyClosing> getClosing(
			@PathVariable
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
			LocalDate businessDate
	) {
		return ResponseEntity.ok(dailyClosingService.getClosing(businessDate));
	}
}
