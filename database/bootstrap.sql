-- Runs once, inside the disposable Compose database.
CREATE DATABASE bamboo;
CREATE DATABASE cedar;
CREATE DATABASE scratch;
CREATE DATABASE sandbox;
GRANT ALL ON bamboo.* TO 'learner'@'%';
GRANT ALL ON cedar.* TO 'learner'@'%';
GRANT ALL ON scratch.* TO 'learner'@'%';
GRANT ALL ON sandbox.* TO 'learner'@'%';
