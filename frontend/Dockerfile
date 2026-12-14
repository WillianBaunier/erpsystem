# ==============================================================================
# Estagio 1: build da interface web
# ==============================================================================
FROM node:18.20-alpine AS build

WORKDIR /web
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
RUN npm run build

# ==============================================================================
# Estagio 2: Nginx com os arquivos estaticos (a configuracao e montada pelo docker-compose)
# ==============================================================================
FROM nginx:1.27-alpine

RUN rm -rf /usr/share/nginx/html/*
COPY --from=build /web/dist /usr/share/nginx/html
