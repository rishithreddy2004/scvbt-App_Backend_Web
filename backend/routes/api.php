<?php
declare(strict_types=1);

use Scvbt\Controllers\AuthController;
use Scvbt\Controllers\BlockchainController;
use Scvbt\Controllers\CertificateController;
use Scvbt\Controllers\HealthController;
use Scvbt\Controllers\NotificationController;
use Scvbt\Controllers\ProfileController;
use Scvbt\Controllers\SearchController;
use Scvbt\Controllers\StudentController;
use Scvbt\Controllers\UniversityController;
use Scvbt\Controllers\VerificationController;
use Scvbt\Middleware\AuthMiddleware;
use Scvbt\Middleware\CorsMiddleware;

$p='/api/v1'; $cors=[CorsMiddleware::class]; $auth=[...$cors,AuthMiddleware::class]; $student=[...$auth,'role.student']; $university=[...$auth,'role.university'];
$router->get($p.'/health',[HealthController::class,'show'],$cors);
foreach ([['register','register'],['verify-email','verifyEmail'],['resend-otp','resendOtp'],['login','login'],['refresh','refresh'],['forgot-password','forgotPassword'],['verify-reset-otp','verifyResetOtp'],['reset-password','resetPassword']] as [$path,$method]) $router->post($p.'/auth/'.$path,[AuthController::class,$method],$cors);
$router->post($p.'/auth/logout',[AuthController::class,'logout'],$auth); $router->post($p.'/auth/logout-all',[AuthController::class,'logoutAll'],$auth);
$router->get($p.'/verify/hash/{certificateHash}',[VerificationController::class,'hash'],$cors); $router->get($p.'/verify/roll-number',[VerificationController::class,'rollNumber'],$cors); $router->get($p.'/verify/certificate/{uuid}',[VerificationController::class,'certificate'],$cors);
$router->get($p.'/blockchain/network',[BlockchainController::class,'network'],$cors); $router->get($p.'/blockchain/blocks',[BlockchainController::class,'blocks'],$cors); $router->get($p.'/blockchain/blocks/{blockNumber}',[BlockchainController::class,'block'],$cors); $router->get($p.'/blockchain/gas-estimate',[BlockchainController::class,'gasEstimate'],$cors); $router->get($p.'/blockchain/contract',[BlockchainController::class,'contract'],$cors);
$router->get($p.'/profile',[ProfileController::class,'show'],$auth); $router->patch($p.'/profile',[ProfileController::class,'update'],$auth); $router->post($p.'/profile/wallet',[ProfileController::class,'wallet'],$auth); $router->post($p.'/profile/change-password',[AuthController::class,'changePassword'],$auth);
$router->get($p.'/profile/notification-preferences',[NotificationController::class,'preferences'],$auth); $router->patch($p.'/profile/notification-preferences',[NotificationController::class,'updatePreferences'],$auth);
$router->get($p.'/notifications',[NotificationController::class,'index'],$auth); $router->patch($p.'/notifications/{uuid}/read',[NotificationController::class,'read'],$auth); $router->post($p.'/notifications/read-all',[NotificationController::class,'readAll'],$auth); $router->get($p.'/certificates/search',[SearchController::class,'certificates'],$auth);
$router->get($p.'/student/dashboard',[StudentController::class,'dashboard'],$student); $router->get($p.'/student/profile',[ProfileController::class,'show'],$student); $router->patch($p.'/student/profile',[ProfileController::class,'update'],$student); $router->get($p.'/student/activity',[StudentController::class,'activity'],$student); $router->get($p.'/student/certificates',[CertificateController::class,'studentIndex'],$student); $router->get($p.'/student/certificates/{uuid}',[CertificateController::class,'studentShow'],$student);
$router->get($p.'/certificates/{uuid}',[CertificateController::class,'show'],$auth); $router->get($p.'/certificates/{uuid}/timeline',[CertificateController::class,'timeline'],$auth); $router->get($p.'/certificates/{uuid}/share',[CertificateController::class,'share'],$auth); $router->get($p.'/certificates/{uuid}/download/json',[CertificateController::class,'downloadJson'],$auth); $router->get($p.'/certificates/{uuid}/download/pdf',[CertificateController::class,'downloadPdf'],$auth); $router->get($p.'/certificates/{id}/transaction-status',[CertificateController::class,'transactionStatus'],$auth);
$router->get($p.'/university/dashboard',[UniversityController::class,'dashboard'],$university); $router->get($p.'/university/students/lookup',[UniversityController::class,'lookupStudent'],$university); $router->post($p.'/university/certificates',[UniversityController::class,'issue'],$university); $router->post($p.'/university/certificates/{certificateId}/record',[UniversityController::class,'record'],$university); $router->post($p.'/university/certificates/{certificateId}/transaction',[UniversityController::class,'transaction'],$university); $router->post($p.'/university/certificates/{uuid}/revoke',[UniversityController::class,'revoke'],$university); $router->post($p.'/university/certificates/{uuid}/record-revocation',[UniversityController::class,'recordRevocation'],$university); $router->post($p.'/university/certificates/{uuid}/revocation-transaction',[UniversityController::class,'revocationTransaction'],$university); $router->post($p.'/university/certificates/bulk/validate',[UniversityController::class,'bulkValidate'],$university); $router->post($p.'/university/certificates/bulk',[UniversityController::class,'bulkCreate'],$university); $router->get($p.'/university/certificate-batches/{uuid}',[UniversityController::class,'bulkStatus'],$university); $router->get($p.'/university/analytics',[UniversityController::class,'analytics'],$university); $router->get($p.'/university/issuers',[UniversityController::class,'issuers'],$university);
