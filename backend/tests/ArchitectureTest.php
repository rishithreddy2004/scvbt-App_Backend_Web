<?php
declare(strict_types=1);

namespace Scvbt\Tests;

use PHPUnit\Framework\TestCase;

final class ArchitectureTest extends TestCase
{
    private string $root;

    protected function setUp(): void
    {
        $this->root = dirname(__DIR__);
    }

    public function testMigrationsUseOnlySupportedApplicationRoles(): void
    {
        $identity = file_get_contents($this->root . '/database/migrations/001_identity_and_security.sql');
        self::assertIsString($identity);
        self::assertStringContainsString("ENUM('STUDENT','UNIVERSITY')", $identity);
        self::assertDoesNotMatchRegularExpression("/ENUM\\([^)]*(ADMIN|EMPLOYER|VERIFIER|RECRUITER|CONTRACT_OWNER)/i", $identity);
    }

    public function testSecretsAreNotEmbeddedInOperationsFiles(): void
    {
        foreach (['Dockerfile', 'docker-compose.yml', 'docker/entrypoint.sh'] as $file) {
            $contents = file_get_contents($this->root . '/' . $file);
            self::assertIsString($contents);
            self::assertDoesNotMatchRegularExpression('/(JWT_SECRET|MAIL_PASSWORD)\s*[:=]\s*["\']?[A-Za-z0-9]{12,}/', $contents);
        }
    }

    public function testComposeHasOnlyApiAndMysqlServicesAndNamedVolume(): void
    {
        $compose = file_get_contents($this->root . '/docker-compose.yml');
        self::assertIsString($compose);
        self::assertStringContainsString('  api:', $compose);
        self::assertStringContainsString('  mysql:', $compose);
        self::assertStringContainsString('scvbt_mysql_data:', $compose);
        self::assertStringNotContainsString('redis:', strtolower($compose));
    }

    public function testEveryMigrationHasEngineAndUtf8mb4(): void
    {
        foreach (glob($this->root . '/database/migrations/*.sql') ?: [] as $migration) {
            $sql = file_get_contents($migration);
            self::assertIsString($sql);
            self::assertSame(substr_count(strtoupper($sql), 'CREATE TABLE'), substr_count($sql, 'ENGINE=InnoDB'));
            self::assertSame(substr_count(strtoupper($sql), 'CREATE TABLE'), substr_count($sql, 'CHARSET=utf8mb4'));
        }
    }
}
