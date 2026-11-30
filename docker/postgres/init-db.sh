#!/bin/bash
# Script này chỉ chạy đúng 1 lần, lúc container postgres khởi tạo data
# directory lần đầu (image chính thức của Postgres tự gọi mọi script trong
# /docker-entrypoint-initdb.d/). Mục đích: tạo thêm 2 database riêng cho
# product-service và order-service, theo đúng mô hình "database per service"
# (mỗi microservice có schema/database của riêng mình, không dùng chung).
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    CREATE DATABASE product_db;
    CREATE DATABASE order_db;
EOSQL
