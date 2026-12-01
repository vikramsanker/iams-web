-- Job requests and clients were specific to calibration laboratories and are no longer part of IAMS.
DELETE FROM role_permission WHERE permission IN ('CLIENTS', 'JOB_REQUESTS');
DROP TABLE job_request_item;
DROP TABLE job_request;
DROP TABLE client;
