FROM node:24-alpine AS build
WORKDIR /workspace
COPY package*.json ./
RUN npm ci --ignore-scripts --no-audit --no-fund
COPY . .
RUN npm run build:production

FROM nginxinc/nginx-unprivileged:alpine AS runtime
USER 101
ENV API_GATEWAY_URL=http://api-gateway:8080
ENV NGINX_ENVSUBST_FILTER=^API_GATEWAY_URL$
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /workspace/dist/flashcampaign-web/browser /usr/share/nginx/html
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 CMD wget -qO- http://127.0.0.1:8080/healthz || exit 1
