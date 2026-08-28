<?php
declare(strict_types=1);
namespace Scvbt\Services;

use PhpOffice\PhpSpreadsheet\IOFactory;
use Scvbt\Exceptions\NotFoundException;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Repositories\BatchRepository;
use Scvbt\Validators\CertificateValidator;

final class BulkCertificateService
{
    private const MAX_BYTES = 5242880;
    private const MAX_ROWS = 1000;
    private BatchRepository $batches;private CertificateService $certificates;private CertificateValidator $validator;
    public function __construct(BatchRepository $batches,CertificateService $certificates,CertificateValidator $validator){$this->batches=$batches;$this->certificates=$certificates;$this->validator=$validator;}

    public function validateUpload(array $file): array
    {
        [$rows,$name]=$this->read($file);$valid=[];$errors=[];
        foreach($rows as $index=>$row){try{$valid[]=['row'=>$index+2,'data'=>$this->validator->issuance($this->map($row))];}catch(ValidationException $e){$errors[]=['row'=>$index+2,'errors'=>$e->errors];}}
        return ['sourceFileName'=>$name,'totalRows'=>count($rows),'validRows'=>count($valid),'invalidRows'=>count($errors),'errors'=>$errors,'validData'=>array_column($valid,'data')];
    }

    public function create(int $universityId,array $rows,?string $source=null): array
    {
        if($rows===[]||count($rows)>self::MAX_ROWS)throw new ValidationException(['rows'=>'Provide between 1 and '.self::MAX_ROWS.' certificate rows.']);
        $batch=$this->batches->create($universityId,$source,count($rows),'PROCESSING');$completed=0;$failed=0;
        foreach($rows as $i=>$row){try{$certificate=$this->certificates->issue($universityId,is_array($row)?$row:[],null);$this->batches->item($batch['id'],$i+1,'CREATED',null,$certificate['id']);$completed++;}catch(\Throwable $e){$this->batches->item($batch['id'],$i+1,'FAILED','Certificate row could not be created.');$failed++;}}
        $this->batches->finish($batch['id'],$completed,$failed);return ['batchId'=>$batch['uuid'],'total'=>count($rows),'completed'=>$completed,'remaining'=>0,'failed'=>$failed,'status'=>$failed===0?'COMPLETED':($completed===0?'FAILED':'PARTIAL')];
    }
    public function status(int $universityId,string $uuid): array { $batch=$this->batches->owned($this->validator->uuid($uuid),$universityId);if(!$batch)throw new NotFoundException('Certificate batch not found.');return ['uuid'=>$batch['uuid'],'total'=>(int)$batch['total'],'completed'=>(int)$batch['completed'],'remaining'=>(int)$batch['remaining'],'failed'=>(int)$batch['failed'],'status'=>$batch['status'],'createdAt'=>$this->iso($batch['created_at']??null),'updatedAt'=>$this->iso($batch['updated_at']??null)]; }
    private function read(array $file): array
    {
        $error=(int)($file['error']??UPLOAD_ERR_NO_FILE);if($error!==UPLOAD_ERR_OK)throw new ValidationException(['file'=>'Upload a CSV or XLSX file.']);$size=(int)($file['size']??0);if($size<1||$size>self::MAX_BYTES)throw new ValidationException(['file'=>'File must be no larger than 5 MB.']);$tmp=(string)($file['tmp_name']??'');if(!is_uploaded_file($tmp)&&PHP_SAPI!=='cli')throw new ValidationException(['file'=>'Invalid upload.']);
        $name=basename((string)($file['name']??'upload'));$ext=strtolower(pathinfo($name,PATHINFO_EXTENSION));$mime=(new \finfo(FILEINFO_MIME_TYPE))->file($tmp);$allowed=['csv'=>['text/plain','text/csv','application/csv','application/vnd.ms-excel'],'xlsx'=>['application/vnd.openxmlformats-officedocument.spreadsheetml.sheet','application/zip']];if(!isset($allowed[$ext])||!in_array($mime,$allowed[$ext],true))throw new ValidationException(['file'=>'File contents must be CSV or XLSX.']);
        $rows=[];if($ext==='csv'){$h=fopen($tmp,'rb');if($h===false)throw new ValidationException(['file'=>'Unable to read upload.']);$headers=fgetcsv($h);while(($row=fgetcsv($h))!==false){if(count($rows)>=self::MAX_ROWS)break;if($headers!==false&&count($headers)===count($row))$rows[]=array_combine($headers,$row);}fclose($h);}else{$sheet=IOFactory::load($tmp)->getActiveSheet()->toArray(null,true,true,false);$headers=array_shift($sheet)?:[];foreach(array_slice($sheet,0,self::MAX_ROWS) as $row){if(count($headers)===count($row))$rows[]=array_combine($headers,$row);}}
        if($rows===[])throw new ValidationException(['file'=>'The file contains no certificate rows.']);return [$rows,$name];
    }
    private function map(array $row): array { $normalized=[];foreach($row as $key=>$value)$normalized[preg_replace('/[^a-z0-9]/','',strtolower((string)$key))]=$value;return ['studentName'=>$normalized['studentname']??null,'rollNumber'=>$normalized['rollnumber']??null,'degree'=>$normalized['degree']??null,'programme'=>$normalized['programme']??null,'grade'=>$normalized['grade']??null,'passingYear'=>$normalized['passingyear']??null]; }
    private function iso(?string $value): ?string { return $value===null?null:gmdate('Y-m-d\TH:i:s\Z',strtotime($value.' UTC')); }
}
