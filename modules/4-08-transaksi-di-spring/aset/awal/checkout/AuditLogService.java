package lab.idp.toko.checkout;

import lab.idp.toko.entity.AuditLog;
import lab.idp.toko.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository logs;

    AuditLogService(AuditLogRepository logs) {
        this.logs = logs;
    }

    public void catat(String aksi, String detail) {
        logs.save(new AuditLog(aksi, detail));
    }
}
