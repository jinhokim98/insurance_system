FROM node:22-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY src src
COPY tsconfig.json .
RUN npm run build

FROM node:22-alpine

WORKDIR /app

COPY --from=build /app/package.json .
COPY --from=build /app/dist dist

ENV NODE_ENV=production

EXPOSE 8090

CMD ["node", "dist/server.js"]
