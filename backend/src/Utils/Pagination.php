<?php
declare(strict_types=1);
namespace Scvbt\Utils;

final class Pagination
{
    public static function from(array $query, int $defaultLimit = 20, int $maxLimit = 100): array
    {
        $page = filter_var($query['page'] ?? 1, FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]) ?: 1;
        $limit = filter_var($query['limit'] ?? $defaultLimit, FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]) ?: $defaultLimit;
        $limit = min($limit, $maxLimit);
        return ['page' => $page, 'limit' => $limit, 'offset' => ($page - 1) * $limit];
    }

    public static function result(array $items, int $total, array $pagination): array
    {
        return ['items' => $items, 'pagination' => ['page' => $pagination['page'], 'limit' => $pagination['limit'], 'total' => $total, 'totalPages' => (int) ceil($total / $pagination['limit'])]];
    }
}
