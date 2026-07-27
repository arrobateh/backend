package br.com.loghub.api.repository;

import br.com.loghub.api.entity.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentRecord, Long> {
    boolean existsByEventId(String eventId);
}