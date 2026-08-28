FROM php:8.3-apache

RUN apt-get update \
    && apt-get install -y --no-install-recommends libfreetype6-dev libicu-dev libjpeg62-turbo-dev libpng-dev libzip-dev unzip \
    && docker-php-ext-configure gd --with-freetype --with-jpeg \
    && docker-php-ext-install gd intl pdo_mysql zip \
    && a2enmod rewrite headers \
    && rm -rf /var/lib/apt/lists/*

COPY --from=composer:2 /usr/bin/composer /usr/local/bin/composer

ENV APACHE_DOCUMENT_ROOT=/var/www/html/public
WORKDIR /var/www/html

COPY docker/apache-vhost.conf /etc/apache2/sites-available/000-default.conf
COPY composer.json ./
RUN composer install --no-dev --no-interaction --no-progress --prefer-dist --optimize-autoloader
COPY . .

RUN mkdir -p storage/logs storage/uploads storage/exports \
    && chown -R www-data:www-data storage

COPY docker/entrypoint.sh /usr/local/bin/scvbt-entrypoint
RUN chmod +x /usr/local/bin/scvbt-entrypoint

EXPOSE 80
ENTRYPOINT ["scvbt-entrypoint"]
CMD ["apache2-foreground"]
