#!/bin/sh
set -eu

if [ ! -f /var/www/html/vendor/autoload.php ]; then
  echo "vendor/autoload.php not found. Installing composer dependencies..."
  composer install --no-interaction --no-progress --prefer-dist --optimize-autoloader
fi

if [ "${RUN_MIGRATIONS:-true}" = "true" ]; then
  php /var/www/html/bin/migrate.php
fi

exec "$@"
