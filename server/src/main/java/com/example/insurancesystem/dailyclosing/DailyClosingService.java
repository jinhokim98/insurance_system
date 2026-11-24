package com.example.insurancesystem.dailyclosing;

import com.example.insurancesystem.dailyclosing.dto.DailyClosingResult;

import java.time.LocalDate;

public interface DailyClosingService {
	// 해당 업무일의 마감을 실행한다.
	DailyClosingResult close(LocalDate businessDate);

	// 저장된 마감 상태를 조회한다.
	DailyClosing getClosing(LocalDate businessDate);
}
