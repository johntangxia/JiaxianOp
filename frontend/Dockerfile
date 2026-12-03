# ---- 构建阶段：vue-tsc 类型检查 + vite build ----
FROM node:22-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# ---- 运行阶段：Nginx 托管静态资源，并把 /api 反向代理给后端 ----
FROM nginx:1.27-alpine
ENV JX_BACKEND=backend NGINX_ENVSUBST_FILTER=^JX_BACKEND$
COPY nginx.conf /etc/nginx/templates/default.conf.template
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 80
