<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Config\Database;
use Scvbt\Http\Request;
use Scvbt\Http\Response;

final class HealthController
{
    private Database $database;
    public function __construct(Database $database) { $this->database = $database; }
    public function show(Request $request): void
    {
        $this->database->pdo()->query('SELECT 1')->fetchColumn();
        Response::success(['api' => 'UP', 'database' => 'UP'], 'SCVBT API is ready.');
    }
}
