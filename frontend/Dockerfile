# ─────────────────────────────────────────────
# Stage 1: Build Vite app
# ─────────────────────────────────────────────
FROM node:22-alpine AS build
WORKDIR /app
ARG VITE_API_BASE_URL=http://localhost:8080
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
COPY package*.json ./
RUN npm ci --silent
COPY . .
RUN npm run build

# ─────────────────────────────────────────────
# Stage 2: Serve with unprivileged nginx
# ─────────────────────────────────────────────
FROM nginxinc/nginx-unprivileged:1-alpine

COPY --from=build --chown=nginx:nginx /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/templates/default.conf.template

ENV PORT=8080
ENV VITE_API_URL=http://localhost:8080
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD wget -qO- http://localhost:${PORT}/index.html || exit 1
