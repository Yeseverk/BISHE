@echo off
cd /d "%~dp0..\web"
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.autoconfigure.exclude=org.redisson.spring.starter.RedissonAutoConfigurationV2
