FROM nginx:1.27-alpine

COPY src /usr/share/nginx/html

EXPOSE 3000

CMD ["/bin/sh", "-c", "sed -i 's/listen       80;/listen       3000;/' /etc/nginx/conf.d/default.conf && nginx -g 'daemon off;'"]
