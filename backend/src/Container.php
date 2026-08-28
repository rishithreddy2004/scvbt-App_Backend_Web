<?php
declare(strict_types=1);
namespace Scvbt;

use Scvbt\Config\Database;

final class Container
{
    private array $instances = [];
    private array $factories = [];
    public function set(string $id, callable $factory): void { $this->factories[$id] = $factory; }
    public function get(string $id): object
    {
        if (isset($this->instances[$id])) return $this->instances[$id];
        if (isset($this->factories[$id])) return $this->instances[$id] = ($this->factories[$id])($this);
        if ($id === Database::class) return $this->instances[$id] = new Database();
        $reflection = new \ReflectionClass($id); $constructor = $reflection->getConstructor();
        if ($constructor === null) return $this->instances[$id] = $reflection->newInstance();
        $arguments = array_map(fn($parameter) => $this->get($parameter->getType()->getName()), $constructor->getParameters());
        return $this->instances[$id] = $reflection->newInstanceArgs($arguments);
    }
}
