#!/bin/sh
set -e

# Set defaults
PORT=${PORT:-3000}
VITE_API_URL=${VITE_API_URL:-http://localhost:8080}

# Replace variables in nginx config
envsubst '$PORT $VITE_API_URL' < /etc/nginx/conf.d/default.conf.template > /etc/nginx/conf.d/default.conf

# Start nginx
exec nginx -g 'daemon off;'
