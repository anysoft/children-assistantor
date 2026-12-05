FROM node:24-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

FROM nginx:1.29-alpine
ENV SAMWAF_TRUSTED_PROXY=127.0.0.1/32 NGINX_ENVSUBST_FILTER=^SAMWAF_TRUSTED_PROXY$
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
