FROM node:24-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
ARG VITE_API_BASE_URL
RUN npm run build

FROM nginx:1.29-alpine
ENV API_UPSTREAM=http://backend:8080
ENV NGINX_ENVSUBST_FILTER="^(API_UPSTREAM|TRUSTED_PROXY)$"
COPY --chmod=755 proxy-defaults.envsh /docker-entrypoint.d/19-proxy-defaults.envsh
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
