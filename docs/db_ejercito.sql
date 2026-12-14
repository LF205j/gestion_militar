-- MariaDB dump 10.19  Distrib 10.4.32-MariaDB, for Win64 (AMD64)
--
-- Host: localhost    Database: db_ejercito
-- ------------------------------------------------------
-- Server version	10.4.32-MariaDB

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `db_ejercito`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `db_ejercito` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci */;

USE `db_ejercito`;

--
-- Table structure for table `compania`
--

DROP TABLE IF EXISTS `compania`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `compania` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `actividad_principal` varchar(255) NOT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `compania`
--

LOCK TABLES `compania` WRITE;
/*!40000 ALTER TABLE `compania` DISABLE KEYS */;
INSERT INTO `compania` VALUES (1,'Operaciones Especiales y Tácticas',1),(2,'Logística, Intendencia y Abastecimiento',1),(3,'Telecomunicaciones y Ciberdefensa',1),(5,'Compañia de prueba',1);
/*!40000 ALTER TABLE `compania` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cuartel`
--

DROP TABLE IF EXISTS `cuartel`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `cuartel` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `nombre_cuartel` varchar(100) NOT NULL,
  `ubicacion` varchar(100) NOT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cuartel`
--

LOCK TABLES `cuartel` WRITE;
/*!40000 ALTER TABLE `cuartel` DISABLE KEYS */;
INSERT INTO `cuartel` VALUES (1,'Cuartel General San Martín de Guemes','Buenos Aires - Campo de Mayo',1),(2,'Brigada de Montaña V','Salta - San Lorenzo',1),(3,'Base Antártica Esperanza','Antártida Argentina',0),(4,'Es de prueba','Villa urquiza',0);
/*!40000 ALTER TABLE `cuartel` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cuartel_compania`
--

DROP TABLE IF EXISTS `cuartel_compania`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `cuartel_compania` (
  `id_cuartel` bigint(20) NOT NULL,
  `id_compania` bigint(20) NOT NULL,
  KEY `FKm8pkm78wb5vdnig7hwcb6snva` (`id_compania`),
  KEY `FKic9myd9cft79nesv8rwajdl1s` (`id_cuartel`),
  CONSTRAINT `FKic9myd9cft79nesv8rwajdl1s` FOREIGN KEY (`id_cuartel`) REFERENCES `cuartel` (`id`),
  CONSTRAINT `FKm8pkm78wb5vdnig7hwcb6snva` FOREIGN KEY (`id_compania`) REFERENCES `compania` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cuartel_compania`
--

LOCK TABLES `cuartel_compania` WRITE;
/*!40000 ALTER TABLE `cuartel_compania` DISABLE KEYS */;
INSERT INTO `cuartel_compania` VALUES (1,1),(1,2),(1,3),(2,1),(2,2),(3,3);
/*!40000 ALTER TABLE `cuartel_compania` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cuerpo`
--

DROP TABLE IF EXISTS `cuerpo`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `cuerpo` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `denominacion_cuerpo` varchar(255) NOT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cuerpo`
--

LOCK TABLES `cuerpo` WRITE;
/*!40000 ALTER TABLE `cuerpo` DISABLE KEYS */;
INSERT INTO `cuerpo` VALUES (1,'Infantería',1),(2,'Caballería Blindada',1),(3,'Comunicaciones e Inteligencia',1),(4,'Cuerpo de prueba',0);
/*!40000 ALTER TABLE `cuerpo` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `permiso`
--

DROP TABLE IF EXISTS `permiso`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `permiso` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `accion` enum('BORRAR','CONSULTAR','CREAR','MODIFICAR') NOT NULL,
  `nombre` varchar(60) NOT NULL,
  `recurso` enum('COMPANIA','CUARTEL','CUERPO','ROL','SERVICIO','USUARIO') NOT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnwe6lkk7x7sbw94xcmbwgvycu` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `permiso`
--

LOCK TABLES `permiso` WRITE;
/*!40000 ALTER TABLE `permiso` DISABLE KEYS */;
INSERT INTO `permiso` VALUES (1,'CONSULTAR','CUARTEL_CONSULTAR','CUARTEL',1),(2,'CREAR','CUARTEL_CREAR','CUARTEL',1),(3,'MODIFICAR','CUARTEL_MODIFICAR','CUARTEL',1),(4,'BORRAR','CUARTEL_BORRAR','CUARTEL',1),(5,'CONSULTAR','CUERPO_CONSULTAR','CUERPO',1),(6,'CREAR','CUERPO_CREAR','CUERPO',1),(7,'MODIFICAR','CUERPO_MODIFICAR','CUERPO',1),(8,'BORRAR','CUERPO_BORRAR','CUERPO',1),(9,'CONSULTAR','COMPANIA_CONSULTAR','COMPANIA',1),(10,'CREAR','COMPANIA_CREAR','COMPANIA',1),(11,'MODIFICAR','COMPANIA_MODIFICAR','COMPANIA',1),(12,'BORRAR','COMPANIA_BORRAR','COMPANIA',1),(13,'CONSULTAR','SERVICIO_CONSULTAR','SERVICIO',1),(14,'CREAR','SERVICIO_CREAR','SERVICIO',1),(15,'MODIFICAR','SERVICIO_MODIFICAR','SERVICIO',1),(16,'BORRAR','SERVICIO_BORRAR','SERVICIO',1),(17,'CONSULTAR','USUARIO_CONSULTAR','USUARIO',1),(18,'CREAR','USUARIO_CREAR','USUARIO',1),(19,'MODIFICAR','USUARIO_MODIFICAR','USUARIO',1),(20,'BORRAR','USUARIO_BORRAR','USUARIO',1),(21,'CONSULTAR','ROL_CONSULTAR','ROL',1),(22,'CREAR','ROL_CREAR','ROL',1),(23,'MODIFICAR','ROL_MODIFICAR','ROL',1),(24,'BORRAR','ROL_BORRAR','ROL',1);
/*!40000 ALTER TABLE `permiso` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `realiza_servicio`
--

DROP TABLE IF EXISTS `realiza_servicio`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `realiza_servicio` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `fecha_realizacion` date NOT NULL,
  `observaciones` varchar(255) DEFAULT NULL,
  `realizado` bit(1) NOT NULL,
  `id_servicio` bigint(20) DEFAULT NULL,
  `id_usuario` bigint(20) DEFAULT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `FKjowqbhfbe8nvhqmyk0f9igv44` (`id_servicio`),
  KEY `FK36qtea2f8gk178957j3pqc59y` (`id_usuario`),
  CONSTRAINT `FK36qtea2f8gk178957j3pqc59y` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id`),
  CONSTRAINT `FKjowqbhfbe8nvhqmyk0f9igv44` FOREIGN KEY (`id_servicio`) REFERENCES `servicios` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `realiza_servicio`
--

LOCK TABLES `realiza_servicio` WRITE;
/*!40000 ALTER TABLE `realiza_servicio` DISABLE KEYS */;
INSERT INTO `realiza_servicio` VALUES (1,'2026-09-20','Guardia cumplida sin novedades en puesto 1',b'1',1,4,1),(2,'2026-09-22','Mantenimiento del parque de armas livianas',b'1',2,4,1),(3,'2026-09-23','Patrullaje asignado en zona este',b'0',3,5,1),(4,'2026-09-24','Operación de radio en torre de control',b'0',4,6,1),(5,'2026-09-28','Servicio regular asignado para soldado de prueba',b'1',5,7,1),(6,'2026-09-28','Comando General y Supervisión Estratégica',b'1',1,1,1),(7,'2026-09-28','Comando General y Supervisión Estratégica',b'1',1,2,1),(8,'2026-09-28','Supervisión técnica y mantenimiento operativo',b'1',2,3,1);
/*!40000 ALTER TABLE `realiza_servicio` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rol`
--

DROP TABLE IF EXISTS `rol`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `rol` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `nivel_jerarquia` int(11) DEFAULT NULL,
  `nombre` varchar(50) NOT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  `es_sistema` bit(1) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK43kr6s7bts1wqfv43f7jd87kp` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rol`
--

LOCK TABLES `rol` WRITE;
/*!40000 ALTER TABLE `rol` DISABLE KEYS */;
INSERT INTO `rol` VALUES (1,3,'ROLE_OFICIAL',1,b'1'),(2,2,'ROLE_SUBOFICIAL',1,b'1'),(3,1,'ROLE_SOLDADO',1,b'1'),(4,1,'ROLE_ROL DE PRUEBA',1,b'0');
/*!40000 ALTER TABLE `rol` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rol_permisos`
--

DROP TABLE IF EXISTS `rol_permisos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `rol_permisos` (
  `rol_id` bigint(20) NOT NULL,
  `permiso_id` bigint(20) NOT NULL,
  PRIMARY KEY (`rol_id`,`permiso_id`),
  KEY `FKk2d9fp4rexweuqhxv96kvwyfs` (`permiso_id`),
  CONSTRAINT `FKk2d9fp4rexweuqhxv96kvwyfs` FOREIGN KEY (`permiso_id`) REFERENCES `permiso` (`id`),
  CONSTRAINT `FKsm8nhys123yjn6ky9hsyxg4jq` FOREIGN KEY (`rol_id`) REFERENCES `rol` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rol_permisos`
--

LOCK TABLES `rol_permisos` WRITE;
/*!40000 ALTER TABLE `rol_permisos` DISABLE KEYS */;
INSERT INTO `rol_permisos` VALUES (1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),(1,9),(1,10),(1,11),(1,12),(1,13),(1,14),(1,15),(1,16),(1,17),(1,18),(1,19),(1,20),(1,21),(1,22),(1,23),(1,24),(2,1),(2,3),(2,5),(2,7),(2,9),(2,10),(2,11),(2,13),(2,14),(2,15),(2,16),(2,17),(2,18),(2,19),(2,20),(3,1),(3,5),(3,9),(3,13),(4,1),(4,2),(4,3),(4,4),(4,5),(4,6),(4,9),(4,13);
/*!40000 ALTER TABLE `rol_permisos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `servicios`
--

DROP TABLE IF EXISTS `servicios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `servicios` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `descripcion_servicio` varchar(255) NOT NULL,
  `nombre_servicio` varchar(255) NOT NULL,
  `rango` int(11) NOT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `servicios`
--

LOCK TABLES `servicios` WRITE;
/*!40000 ALTER TABLE `servicios` DISABLE KEYS */;
INSERT INTO `servicios` VALUES (1,'Custodia perimetral nocturna del puesto principal','Guardia de Puertas Nocturnas',3,1),(2,'Limpieza e inspección de fusiles y pertrechos tácticos','Mantenimiento de Armamento',2,1),(3,'Ronda motorizada en el sector asignado','Patrulla Fronteriza',3,1),(4,'Monitoreo continuo de frecuencias de enlace militar','Operador de Radio y Comunicaciones',2,1),(5,'Control de relevos y novedades diarias en el cuartel','Supervisión General de Guardia',1,1);
/*!40000 ALTER TABLE `servicios` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuario`
--

DROP TABLE IF EXISTS `usuario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `usuario` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `apellido` varchar(100) NOT NULL,
  `contrasenia` varchar(255) NOT NULL,
  `email` varchar(30) NOT NULL,
  `nombre` varchar(100) NOT NULL,
  `id_compania` bigint(20) DEFAULT NULL,
  `id_cuartel` bigint(20) DEFAULT NULL,
  `id_cuerpo` bigint(20) DEFAULT NULL,
  `id_rol` bigint(20) DEFAULT NULL,
  `estado` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK5171l57faosmj8myawaucatdw` (`email`),
  KEY `FK598ji8o0khosew8vs71vh7t6k` (`id_compania`),
  KEY `FKffmptro7a1qyfvli48ltkx9jm` (`id_cuartel`),
  KEY `FK9xbbonjy89afrsqx2bg4h6580` (`id_cuerpo`),
  KEY `FKmyv3138vvci6kaq3y5kt4cntu` (`id_rol`),
  CONSTRAINT `FK598ji8o0khosew8vs71vh7t6k` FOREIGN KEY (`id_compania`) REFERENCES `compania` (`id`),
  CONSTRAINT `FK9xbbonjy89afrsqx2bg4h6580` FOREIGN KEY (`id_cuerpo`) REFERENCES `cuerpo` (`id`),
  CONSTRAINT `FKffmptro7a1qyfvli48ltkx9jm` FOREIGN KEY (`id_cuartel`) REFERENCES `cuartel` (`id`),
  CONSTRAINT `FKmyv3138vvci6kaq3y5kt4cntu` FOREIGN KEY (`id_rol`) REFERENCES `rol` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuario`
--

LOCK TABLES `usuario` WRITE;
/*!40000 ALTER TABLE `usuario` DISABLE KEYS */;
INSERT INTO `usuario` VALUES (1,'General','$2a$10$v5D0836HTuId9x82e6cWBeMlFsGD5EMD03KWtShu9dN4N9v5dTRvq','admin@defensa.gob.ar','Administrador',1,1,1,1,1),(2,'Güemes','$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO','oficial@defensa.gob.ar','Martín',2,2,2,1,1),(3,'Pérez','$2a$10$/giOXwrZsIbouoikylJ85.EeuZPeFVxucmCZe5ke4a2ioD6JnNBWS','suboficial@defensa.gob.ar','Esteban',3,2,3,2,1),(4,'Benítez','$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO','soldado1@defensa.gob.ar','Lucas',1,1,1,3,1),(5,'Navarro','$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO','soldado2@defensa.gob.ar','Franco',2,2,2,3,1),(6,'Romero','$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO','soldado3@defensa.gob.ar','Joaquín',3,3,3,3,1),(7,'López','$2a$10$oHzJPlzADE1EedKgzaZ1rueYhJrDdq6YyNyhmZo/2fJA1wAxhDXXW','soldado@defensa.gob.ar','Soldado',1,1,1,3,1),(8,'Morgan','$2a$10$eIJjwpqyWE.3YI5i522jZe9mMUFOYgnVCiTzqRWrAx2MJgAfJQJZu','morgan@gmail.com','Arthur',NULL,NULL,NULL,4,1);
/*!40000 ALTER TABLE `usuario` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-14 16:48:37
