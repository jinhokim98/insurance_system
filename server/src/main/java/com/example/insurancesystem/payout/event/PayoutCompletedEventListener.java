package com.example.insurancesystem.payout.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class PayoutCompletedEventListener {
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void handle(PayoutCompleteEvent event) {
		log.info(
				"payout completed payoutId={} receiptId={} managerId={} amount={} " +
						"ledgerReferenceType=PAYOUT ledgerReferenceId={}",
				event.payoutId(),
				event.receiptId(),
				event.managerId(),
				event.amount(),
				event.payoutId()
		);
	}
}
