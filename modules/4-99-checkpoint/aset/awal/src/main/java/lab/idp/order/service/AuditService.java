package lab.idp.order.service;

import lab.idp.order.entity.AuditLog;
import lab.idp.order.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository logs;

    AuditService(AuditLogRepository logs) {
        this.logs = logs;
    }

    @Transactional
    public void catat(String aksi, String detail) {
        logs.save(new AuditLog(aksi, detail));
    }
}
