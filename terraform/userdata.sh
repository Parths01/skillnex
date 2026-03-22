#!/bin/bash
# ─────────────────────────────────────────────────────────────────────────────
# EC2 User Data – installs Docker, Docker Compose, pulls app, starts services
# Runs ONCE on first boot of the EC2 instance
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

# Install Docker
curl -fsSL https://get.docker.com | sh
systemctl enable docker
systemctl start docker

# Install Docker Compose plugin
mkdir -p /usr/local/lib/docker/cli-plugins
curl -SL "https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64" \
     -o /usr/local/lib/docker/cli-plugins/docker-compose
chmod +x /usr/local/lib/docker/cli-plugins/docker-compose

# Install AWS CLI
apt-get install -y awscli unzip

# Clone the project
mkdir -p /opt/skillnex
cd /opt/skillnex
# git clone https://github.com/YOUR_ORG/skillnex.git .

# Create env file (secrets injected via AWS Secrets Manager or CI/CD)
cat > /opt/skillnex/.env.prod << 'EOF'
MYSQL_ROOT_PASSWORD=CHANGE_ME
JWT_SECRET=CHANGE_ME
GEMINI_API_KEY=CHANGE_ME
CORS_ALLOWED_ORIGINS=https://skillnex.com
DOCKER_REGISTRY=ghcr.io/YOUR_ORG
IMAGE_TAG=latest
EOF

echo "✅ User data complete. Deploy the app via CI/CD."
