package lab.idp.notif.web;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Alat intip: keadaan semua ThreadPoolTaskExecutor. Tidak membuat executor baru. */
@RestController
public class StatusController {

    private final ObjectProvider<ApplicationContext> context;

    public StatusController(ObjectProvider<ApplicationContext> context) {
        this.context = context;
    }

    @GetMapping("/status")
    public Map<String, String> status() {
        Map<String, String> hasil = new TreeMap<>();
        context.getObject().getBeansOfType(ThreadPoolTaskExecutor.class, false, false)
                .forEach((nama, e) -> {
                    ThreadPoolExecutor p = e.getThreadPoolExecutor();
                    hasil.put(nama, "core=" + p.getCorePoolSize() + " max=" + p.getMaximumPoolSize()
                            + " pool=" + p.getPoolSize() + " aktif=" + p.getActiveCount()
                            + " antre=" + p.getQueue().size() + " selesai=" + p.getCompletedTaskCount());
                });
        System.gc();
        Runtime r = Runtime.getRuntime();
        hasil.put("heapTerpakaiMb", String.valueOf((r.totalMemory() - r.freeMemory()) / 1_048_576));
        return hasil;
    }
}
