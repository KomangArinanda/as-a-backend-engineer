package lab.idp.toko;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.penyiar", havingValue = "redis")
public class PenyiarRedis implements Penyiar, DisposableBean {
    private final StringRedisTemplate redis;
    private final RedisMessageListenerContainer wadah = new RedisMessageListenerContainer();

    public PenyiarRedis(StringRedisTemplate redis, RedisConnectionFactory koneksi) {
        this.redis = redis;
        wadah.setConnectionFactory(koneksi);
        wadah.setTaskExecutor(Runnable::run); // proses berurutan, di thread penerima
        wadah.afterPropertiesSet();
        wadah.start();
    }

    @Override
    public void siarkan(String saluran, String pesan) {
        redis.convertAndSend(saluran, pesan);
    }

    @Override
    public void dengarkan(String saluran, Consumer<String> penerima) {
        wadah.addMessageListener(
                (m, pola) -> penerima.accept(new String(m.getBody(), StandardCharsets.UTF_8)),
                new ChannelTopic(saluran));
    }

    @Override
    public void destroy() throws Exception {
        wadah.destroy();
    }
}
