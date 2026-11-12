package com.example.insurancesystem.receipt;

import java.util.Optional;
import java.util.List;

public interface ReceiptRepository {
	int assignReceipt(long receiptId, long managerId);

	List<Receipt> findByCustomerId(long customerId);

	List<Receipt> findByContractId(long contractId);

	List<Receipt> findByManagerId(long managerId);

	List<Receipt> findByManagerIdAndStatus(long managerId, ReceiptStatus receiptStatus);

	int startReview(long receiptId, long managerId);

	int updateStatus(long receiptId, long managerId, ReceiptStatus currentStatus, ReceiptStatus nextStatus);

	Optional<Receipt> findByIdAndManagerId(long receiptId, long managerId);

	Optional<Receipt> findByIdAndCustomerId(long receiptId, long customerId);

	Optional<Receipt> findById(long id);

	Receipt createReceipt(ReceiptRequest request);

	int updateReceipt(long id, ReceiptRequest request);

	int deleteReceipt(long id);

	List<Receipt> findByReceiptStatus(ReceiptStatus receiptStatus);
}
