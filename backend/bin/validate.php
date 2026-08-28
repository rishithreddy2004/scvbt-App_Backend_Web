<?php
declare(strict_types=1);

$root=dirname(__DIR__);$failures=[];
spl_autoload_register(function(string $class)use($root):void{$prefix='Scvbt\\';if(strpos($class,$prefix)!==0)return;$file=$root.'/src/'.str_replace('\\','/',substr($class,strlen($prefix))).'.php';if(is_file($file))require_once $file;});
$assert=function(bool $ok,string $message)use(&$failures):void{if(!$ok)$failures[]=$message;};

$migrations=glob($root.'/database/migrations/*.sql')?:[];$assert(count($migrations)>=3,'Ordered migrations are missing.');
foreach($migrations as $file){$sql=file_get_contents($file);$tables=substr_count(strtoupper($sql),'CREATE TABLE');$assert($tables===substr_count($sql,'ENGINE=InnoDB'),basename($file).' must use InnoDB for every table.');$assert($tables===substr_count($sql,'CHARSET=utf8mb4'),basename($file).' must use utf8mb4 for every table.');}
$identity=file_get_contents($migrations[0]);$assert(strpos($identity,"ENUM('STUDENT','UNIVERSITY')")!==false,'Role constraint is not exact.');
$assert(!preg_match('/\b(ADMIN|EMPLOYER|VERIFIER|RECRUITER|CONTRACT_OWNER)\b/',$identity),'Forbidden application role found.');

$states=new Scvbt\Blockchain\CertificateStateMachine();
foreach([['PENDING','CONFIRMED'],['PENDING','FAILED'],['CONFIRMED','REVOKED']] as $transition){try{$states->assertTransition(...$transition);}catch(Throwable){$failures[]='Allowed certificate transition rejected.';}}
try{$states->assertTransition('REVOKED','CONFIRMED');$failures[]='Invalid certificate transition accepted.';}catch(Throwable){}

$routes=file_get_contents($root.'/routes/api.php');foreach(['/api/v1','verify/hash','student/dashboard','university/certificates','notification-preferences'] as $needle)$assert(strpos($routes,$needle)!==false,'Route coverage missing: '.$needle);
$all='';foreach(new RecursiveIteratorIterator(new RecursiveDirectoryIterator($root.'/src')) as $file)if($file->isFile()&&$file->getExtension()==='php')$all.=file_get_contents($file->getPathname());
$assert(stripos($all,'private key')===false&&stripos($all,'seed phrase')===false,'Custody secret terminology found in runtime source.');
$assert(!preg_match('/password\s*=\s*["\'][^"\']+["\']/i',$all),'Hardcoded password-like secret found.');
$assert(stripos($all,'redis')===false,'Redis dependency found.');

if($failures){fwrite(STDERR,implode(PHP_EOL,$failures).PHP_EOL);exit(1);}echo "SCVBT backend structural validation passed.\n";
