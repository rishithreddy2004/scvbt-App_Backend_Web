<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\NotificationService;

final class NotificationController
{
    private NotificationService $service;
    public function __construct(NotificationService $service) { $this->service=$service; }
    public function index(Request $request): void { Response::success($this->service->list($this->userId($request),$request->query),'Notifications retrieved.'); }
    public function read(Request $request): void { Response::success($this->service->read($this->userId($request),(string)($request->attributes['uuid']??'')),'Notification marked as read.'); }
    public function readAll(Request $request): void { Response::success($this->service->readAll($this->userId($request)),'Notifications marked as read.'); }
    public function preferences(Request $request): void { Response::success($this->service->preferences($this->userId($request)),'Notification preferences retrieved.'); }
    public function updatePreferences(Request $request): void { Response::success($this->service->updatePreferences($this->userId($request),$request->body),'Notification preferences updated.'); }
    private function userId(Request $request): int { $u=$request->attributes['user']??null;$id=$request->attributes['userId']??(is_array($u)?($u['id']??null):null);if(!is_int($id)&&!(is_string($id)&&ctype_digit($id)))throw new AuthenticationException();return(int)$id; }
}
