# "VPS tiruan": container Linux untuk latihan SSH, user, service, dan firewall.
FROM ubuntu:24.04
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
      openssh-server sudo ufw iptables nginx openssl curl iproute2 systemd \
 && rm -rf /var/lib/apt/lists/*
RUN useradd -m -s /bin/bash deploy && echo 'deploy:latihan' | chpasswd && usermod -aG sudo deploy \
 && mkdir -p /run/sshd /home/deploy/.ssh && chmod 700 /home/deploy/.ssh && chown deploy:deploy /home/deploy/.ssh \
 && printf 'PermitRootLogin no\nPasswordAuthentication no\n' > /etc/ssh/sshd_config.d/00-latihan.conf
RUN openssl req -x509 -newkey rsa:2048 -nodes -days 30 -subj /CN=vps.test \
      -keyout /etc/ssl/private/vps.key -out /etc/ssl/certs/vps.crt
COPY vps-web.conf /etc/nginx/sites-available/default
CMD ["sh", "-c", "nginx && exec /usr/sbin/sshd -D -e"]
