FROM node:22-alpine
WORKDIR /app
COPY package.json package-lock.json ./
COPY node_modules ./node_modules
COPY server.js ./
EXPOSE 9009
CMD ["node", "server.js"]