-- Runs once, inside the disposable Compose database.
CREATE DATABASE bamboo;
CREATE DATABASE cedar;
CREATE DATABASE scratch;
GRANT ALL ON bamboo.* TO 'learner'@'%';
GRANT ALL ON cedar.* TO 'learner'@'%';
GRANT ALL ON scratch.* TO 'learner'@'%';
