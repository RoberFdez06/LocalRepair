-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: localhost    Database: localrepair_db
-- ------------------------------------------------------
-- Server version	8.0.46

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `acreditaciones_profesional`
--

DROP TABLE IF EXISTS `acreditaciones_profesional`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `acreditaciones_profesional` (
  `id_acreditacion` int NOT NULL AUTO_INCREMENT,
  `id_profesional` int NOT NULL,
  `id_categoria` int NOT NULL,
  `numero_licencia` varchar(50) NOT NULL,
  `documento_url` varchar(255) NOT NULL,
  `estado_validacion` enum('PENDIENTE','VALIDADO','RECHAZADO') DEFAULT 'PENDIENTE',
  `fecha_solicitud` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `motivo_revision` varchar(255) DEFAULT NULL,
  `id_admin_revisor` int DEFAULT NULL,
  `fecha_revision` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id_acreditacion`),
  UNIQUE KEY `uk_profesional_categoria` (`id_profesional`,`id_categoria`),
  KEY `fk_acred_categoria` (`id_categoria`),
  KEY `fk_acred_admin` (`id_admin_revisor`),
  CONSTRAINT `fk_acred_admin` FOREIGN KEY (`id_admin_revisor`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL,
  CONSTRAINT `fk_acred_categoria` FOREIGN KEY (`id_categoria`) REFERENCES `categorias_servicio` (`id_categoria`) ON DELETE CASCADE,
  CONSTRAINT `fk_acred_profesional` FOREIGN KEY (`id_profesional`) REFERENCES `profesionales` (`id_profesional`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `acreditaciones_profesional`
--

LOCK TABLES `acreditaciones_profesional` WRITE;
/*!40000 ALTER TABLE `acreditaciones_profesional` DISABLE KEYS */;
INSERT INTO `acreditaciones_profesional` VALUES (1,4,1,'FON-0001','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:01','Alta de demostración',1,'2026-12-02 19:34:01'),(2,5,1,'FON-0002','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:01','Alta de demostración',1,'2026-12-02 19:34:01'),(3,6,2,'ELE-0003','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:01','Alta de demostración',1,'2026-12-02 19:34:01'),(4,7,3,'CER-0004','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:02','Alta de demostración',1,'2026-12-02 19:34:02'),(5,8,4,'CLI-0005','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:02','Alta de demostración',1,'2026-12-02 19:34:02'),(6,9,5,'ALB-0006','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:02','Alta de demostración',1,'2026-12-02 19:34:02'),(7,10,6,'PIN-0007','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:02','Alta de demostración',1,'2026-12-02 19:34:02'),(8,11,2,'ELE-0008','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:03','Alta de demostración',1,'2026-12-02 19:34:03'),(9,12,3,'CER-0009','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:03','Alta de demostración',1,'2026-12-02 19:34:03'),(10,13,4,'CLI-0010','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:03','Alta de demostración',1,'2026-12-02 19:34:03'),(11,14,5,'ALB-0011','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:04','Alta de demostración',1,'2026-12-02 19:34:04'),(12,15,6,'PIN-0012','uploads/licencias/demo.pdf','VALIDADO','2026-12-02 19:34:04','Alta de demostración',1,'2026-12-02 19:34:04');
/*!40000 ALTER TABLE `acreditaciones_profesional` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `adjuntos_solicitud`
--

DROP TABLE IF EXISTS `adjuntos_solicitud`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `adjuntos_solicitud` (
  `id_adjunto` int NOT NULL AUTO_INCREMENT,
  `id_solicitud` int NOT NULL,
  `ruta_archivo` varchar(255) NOT NULL,
  `nombre_original` varchar(255) NOT NULL,
  `fecha_subida` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_adjunto`),
  KEY `idx_adjuntos_solicitud` (`id_solicitud`),
  CONSTRAINT `fk_adjuntos_solicitud` FOREIGN KEY (`id_solicitud`) REFERENCES `solicitudes_averia` (`id_solicitud`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=69 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `adjuntos_solicitud`
--

LOCK TABLES `adjuntos_solicitud` WRITE;
/*!40000 ALTER TABLE `adjuntos_solicitud` DISABLE KEYS */;
INSERT INTO `adjuntos_solicitud` VALUES (1,1,'uploads/averias/a2df8f8a-60bc-4110-8d28-df44f1b27894.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(2,1,'uploads/averias/1cbe1dc9-eb18-4b1b-940d-502598e52960.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(3,2,'uploads/averias/8b7bae32-7615-4b33-a0cc-5fd3d712941d.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(4,2,'uploads/averias/62b64768-569e-4699-bd7c-59dbf9da991a.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(5,3,'uploads/averias/b9d05f54-1d31-4612-b5f4-55fd868a1e93.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(6,3,'uploads/averias/96f0c0f0-13d7-4abf-a2e5-d4c0d168945a.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(7,12,'uploads/averias/695be834-0045-4851-8875-c65a32a13016.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(8,12,'uploads/averias/63c9be29-130b-478d-bb09-59a037e77f89.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(9,13,'uploads/averias/335ab724-a13c-4846-ae99-413e2ce68c4f.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(10,13,'uploads/averias/42171513-f22d-4f4f-b922-483ca19fb71a.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(11,14,'uploads/averias/77db6fc4-22f9-4f74-9a62-5761b402df7f.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(12,14,'uploads/averias/28cf1d23-0956-4264-90cf-557c6866bed1.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(13,15,'uploads/averias/96b1bab9-3271-4452-9298-99e7f7cf4319.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(14,15,'uploads/averias/90f24941-e8bd-409a-a6c8-ea9ff4dbfef4.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(15,16,'uploads/averias/492488ed-3c81-483f-873f-405bd915fbbc.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(16,16,'uploads/averias/4090da7d-147b-4a7e-9096-cf128dfbdca9.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(17,17,'uploads/averias/852497a3-30e3-42b7-a432-29784f645e69.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(18,17,'uploads/averias/4c99ce03-8c51-4575-a0aa-ccb0d9646b1c.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(19,18,'uploads/averias/35bc155d-8e5c-4f12-92b6-0b8848f539de.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(20,18,'uploads/averias/ef10c082-4823-47e3-9d53-f36a0757fb87.png','foto-ejemplo-2.png','2026-12-02 19:34:07'),(21,19,'uploads/averias/a719ea38-83a0-44f5-a6c4-b2f1462055a8.png','foto-ejemplo-1.png','2026-12-02 19:34:07'),(22,19,'uploads/averias/8de1003f-08ea-408e-b170-e7ee1a4135e7.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(23,20,'uploads/averias/1c623189-dde6-4f7d-abef-b60f2fd945c1.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(24,20,'uploads/averias/11954178-2b19-4f2b-9694-424ad031f19f.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(25,21,'uploads/averias/e63fb706-4cf7-4c10-8cda-dc734242dd3d.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(26,21,'uploads/averias/28b402e5-25a7-4846-86fd-3cdf77a7af4e.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(27,22,'uploads/averias/25ad5194-e457-4cc5-85c8-eacef9ebbc80.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(28,22,'uploads/averias/8d4f9452-cfbb-4c65-aad9-6dd5b5361677.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(29,23,'uploads/averias/34b06026-8fbb-4217-a22f-58a62581e27b.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(30,23,'uploads/averias/85b8de39-a0ae-4aae-a589-d386f5955af0.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(31,24,'uploads/averias/eaaf181c-aa8f-42e3-a8c4-9bad0a5ba828.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(32,24,'uploads/averias/32aab14b-6c39-4375-ad03-e2ba74c67897.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(33,25,'uploads/averias/38b20caa-6588-4c9c-a57a-beafb45da7a1.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(34,25,'uploads/averias/7ae2a7f3-6b41-4225-86a6-56fe6781b4a6.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(35,26,'uploads/averias/c1d4f2a3-7529-4fac-8f95-8cb14cfabab0.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(36,26,'uploads/averias/982f1b65-89a5-4067-8f0d-a87c865f048a.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(37,27,'uploads/averias/5123e710-9c50-4bb6-a745-ea0a214eb9c6.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(38,27,'uploads/averias/fb17f76d-45f5-4f13-a397-c88355d848c8.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(39,28,'uploads/averias/803abe6f-bc3c-4c45-a849-2704eb2e77ef.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(40,28,'uploads/averias/c3344a38-c8d0-4323-8ace-eb43b922f016.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(41,29,'uploads/averias/0611eb15-17e8-444a-bf4d-44dc2ea631ff.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(42,29,'uploads/averias/f98d5c6d-d5e9-454c-8fff-8add796fa76e.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(43,30,'uploads/averias/821faecb-e905-4699-bc14-878a14f9027e.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(44,30,'uploads/averias/180af50b-0b06-4faa-975c-85c95511e054.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(45,31,'uploads/averias/5121c780-0954-4f15-95db-f621314afd4d.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(46,31,'uploads/averias/737a4fb8-36c9-48d2-a955-7c8fb06cf9f2.png','foto-ejemplo-2.png','2026-12-02 19:34:08'),(47,32,'uploads/averias/b0c753c1-e3f0-48ed-9903-a61df8f2c444.png','foto-ejemplo-1.png','2026-12-02 19:34:08'),(48,32,'uploads/averias/264f1f4e-bd5d-46c3-bf20-453a8f2be163.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(49,33,'uploads/averias/a0fb3873-8555-4107-9b23-bc44ba46cc6e.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(50,33,'uploads/averias/2ef2df0d-a48f-4269-9b05-2b2c4395020a.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(51,34,'uploads/averias/e2d186d9-2699-4b2e-8888-7628b60865cd.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(52,34,'uploads/averias/1d6a7ed5-e05c-434b-97ce-68adc5520199.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(53,4,'uploads/averias/5badcc60-390f-44d8-85ab-b01f3622d799.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(54,4,'uploads/averias/05d1c19d-7d8b-4d39-b6b8-e02d056d15ea.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(55,5,'uploads/averias/441cf4b9-2b88-4881-bd15-ca45596eb415.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(56,5,'uploads/averias/40457069-cc2f-48a6-8e1f-50c5645946d2.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(57,6,'uploads/averias/3f58895a-4c0d-45c2-bc84-69998084daea.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(58,6,'uploads/averias/e57c81cc-f2b8-4155-a3f0-910812b3f7d1.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(59,7,'uploads/averias/f196b5e9-c2b7-488f-900b-7508bfa740f1.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(60,7,'uploads/averias/80e3c82c-f4b6-4b86-9209-fdf4681fab0a.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(61,8,'uploads/averias/cf028090-178b-49a1-8873-e8af7c4fc020.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(62,8,'uploads/averias/e97583fa-a034-469b-af71-e17efc6162e3.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(63,9,'uploads/averias/9b06cb0a-ae36-49e0-a104-4074d412fbf4.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(64,9,'uploads/averias/c568007e-37f1-4273-8688-55913b3dcbac.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(65,10,'uploads/averias/95154000-a059-4531-94d7-69be11d33aab.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(66,10,'uploads/averias/4028689a-f4c3-49bd-b60d-2cafe09e659a.png','foto-ejemplo-2.png','2026-12-02 19:34:09'),(67,11,'uploads/averias/f4f62518-16d7-4806-8c54-179d95c65097.png','foto-ejemplo-1.png','2026-12-02 19:34:09'),(68,11,'uploads/averias/748d753d-4a16-454d-a570-4fe1115340a3.png','foto-ejemplo-2.png','2026-12-02 19:34:09');
/*!40000 ALTER TABLE `adjuntos_solicitud` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `auditoria_admin`
--

DROP TABLE IF EXISTS `auditoria_admin`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auditoria_admin` (
  `id_auditoria_admin` int NOT NULL AUTO_INCREMENT,
  `id_admin` int DEFAULT NULL,
  `id_usuario_afectado` int DEFAULT NULL,
  `accion` varchar(50) NOT NULL,
  `motivo` varchar(255) NOT NULL,
  `fecha_registro` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_auditoria_admin`),
  KEY `fk_audadm_admin` (`id_admin`),
  KEY `fk_audadm_afectado` (`id_usuario_afectado`),
  KEY `idx_audadm_fecha` (`fecha_registro`),
  CONSTRAINT `fk_audadm_admin` FOREIGN KEY (`id_admin`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL,
  CONSTRAINT `fk_audadm_afectado` FOREIGN KEY (`id_usuario_afectado`) REFERENCES `usuarios` (`id_usuario`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `auditoria_admin`
--

LOCK TABLES `auditoria_admin` WRITE;
/*!40000 ALTER TABLE `auditoria_admin` DISABLE KEYS */;
/*!40000 ALTER TABLE `auditoria_admin` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `auditoria_ia`
--

DROP TABLE IF EXISTS `auditoria_ia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auditoria_ia` (
  `id_auditoria` int NOT NULL AUTO_INCREMENT,
  `id_usuario` int NOT NULL,
  `tipo_operacion` enum('TRIAJE','MATCHING','REDACCION_PRESUPUESTO','SERVIBOT') NOT NULL,
  `prompt_anonimizado` text NOT NULL,
  `respuesta_ia` text NOT NULL,
  `aceptado_por_usuario` tinyint(1) DEFAULT '1',
  `latencia_ms` int DEFAULT NULL,
  `fecha_registro` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_auditoria`),
  KEY `fk_auditoria_usuario` (`id_usuario`),
  CONSTRAINT `fk_auditoria_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `auditoria_ia`
--

LOCK TABLES `auditoria_ia` WRITE;
/*!40000 ALTER TABLE `auditoria_ia` DISABLE KEYS */;
INSERT INTO `auditoria_ia` VALUES (1,7,'SERVIBOT','Consulta a ServiBot (22 caracteres; texto no guardado)','ServiBot: Para la incidencia indicada se recomienda inspección visual previa, verificación de corte de suministros y emisión de presupuesto desglosado.',1,56,'2026-12-02 19:40:34');
/*!40000 ALTER TABLE `auditoria_ia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cancelaciones`
--

DROP TABLE IF EXISTS `cancelaciones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cancelaciones` (
  `id_cancelacion` int NOT NULL AUTO_INCREMENT,
  `id_solicitud` int NOT NULL,
  `id_usuario` int NOT NULL,
  `rol_cancela` enum('CLIENTE','PROFESIONAL') NOT NULL,
  `justificada` tinyint(1) NOT NULL DEFAULT '0',
  `motivo` varchar(255) NOT NULL,
  `horas_antelacion` decimal(7,2) DEFAULT NULL,
  `porcentaje_retencion` decimal(5,2) NOT NULL DEFAULT '0.00',
  `importe_retenido` decimal(8,2) NOT NULL DEFAULT '0.00',
  `fecha_cancelacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_cancelacion`),
  KEY `fk_cancel_solicitud` (`id_solicitud`),
  KEY `idx_cancel_usuario_fecha` (`id_usuario`,`fecha_cancelacion`),
  CONSTRAINT `fk_cancel_solicitud` FOREIGN KEY (`id_solicitud`) REFERENCES `solicitudes_averia` (`id_solicitud`) ON DELETE CASCADE,
  CONSTRAINT `fk_cancel_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cancelaciones`
--

LOCK TABLES `cancelaciones` WRITE;
/*!40000 ALTER TABLE `cancelaciones` DISABLE KEYS */;
/*!40000 ALTER TABLE `cancelaciones` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categorias_servicio`
--

DROP TABLE IF EXISTS `categorias_servicio`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categorias_servicio` (
  `id_categoria` int NOT NULL AUTO_INCREMENT,
  `nombre_categoria` varchar(100) NOT NULL,
  `descripcion` text,
  `porcentaje_comision` decimal(5,2) NOT NULL DEFAULT '10.00',
  `requiere_licencia` tinyint(1) DEFAULT '1',
  PRIMARY KEY (`id_categoria`),
  UNIQUE KEY `nombre_categoria` (`nombre_categoria`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categorias_servicio`
--

LOCK TABLES `categorias_servicio` WRITE;
/*!40000 ALTER TABLE `categorias_servicio` DISABLE KEYS */;
INSERT INTO `categorias_servicio` VALUES (1,'Fontanería','Fugas, tuberías, grifos, calentadores y desatascos',10.00,1),(2,'Electricidad','Instalaciones eléctricas, cuadros, enchufes y cortocircuitos',12.00,1),(3,'Cerrajería','Aperturas, cambio de bombines y cerraduras',10.00,1),(4,'Climatización','Aire acondicionado, calefacción y ventilación',12.00,1),(5,'Albañilería','Reformas, tabiques, humedades y reparaciones de obra',8.00,1),(6,'Pintura','Pintura interior y exterior, lacados y empapelado',8.00,1);
/*!40000 ALTER TABLE `categorias_servicio` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `citas`
--

DROP TABLE IF EXISTS `citas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `citas` (
  `id_cita` int NOT NULL AUTO_INCREMENT,
  `id_presupuesto` int NOT NULL,
  `id_profesional` int NOT NULL,
  `id_cliente` int NOT NULL,
  `fecha_intervencion` date NOT NULL,
  `hora_inicio` time NOT NULL,
  `hora_fin` time NOT NULL,
  `estado_cita` enum('PROGRAMADA','EN_EJECUCION','COMPLETADA','CANCELADA') DEFAULT 'PROGRAMADA',
  PRIMARY KEY (`id_cita`),
  UNIQUE KEY `id_presupuesto` (`id_presupuesto`),
  KEY `fk_citas_cliente` (`id_cliente`),
  KEY `idx_citas_agenda` (`id_profesional`,`fecha_intervencion`,`hora_inicio`,`hora_fin`),
  CONSTRAINT `fk_citas_cliente` FOREIGN KEY (`id_cliente`) REFERENCES `clientes` (`id_cliente`) ON DELETE RESTRICT,
  CONSTRAINT `fk_citas_presupuesto` FOREIGN KEY (`id_presupuesto`) REFERENCES `presupuestos` (`id_presupuesto`) ON DELETE CASCADE,
  CONSTRAINT `fk_citas_profesional` FOREIGN KEY (`id_profesional`) REFERENCES `profesionales` (`id_profesional`) ON DELETE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `citas`
--

LOCK TABLES `citas` WRITE;
/*!40000 ALTER TABLE `citas` DISABLE KEYS */;
INSERT INTO `citas` VALUES (1,1,4,20,'2026-11-30','09:00:00','11:00:00','COMPLETADA'),(2,2,6,20,'2026-11-26','09:00:00','11:00:00','COMPLETADA'),(3,3,5,20,'2026-11-21','16:00:00','18:00:00','COMPLETADA'),(4,4,6,20,'2026-11-16','09:00:00','11:00:00','COMPLETADA'),(5,5,4,20,'2026-11-10','09:00:00','11:00:00','COMPLETADA'),(6,6,5,20,'2026-11-05','09:00:00','11:00:00','COMPLETADA'),(7,7,6,20,'2026-10-28','16:00:00','18:00:00','COMPLETADA'),(8,8,4,20,'2026-10-20','09:00:00','11:00:00','COMPLETADA'),(9,9,5,20,'2026-10-11','09:00:00','11:00:00','COMPLETADA'),(10,10,6,20,'2026-10-02','09:00:00','11:00:00','COMPLETADA'),(11,11,4,20,'2026-09-19','16:00:00','18:00:00','COMPLETADA'),(12,12,6,20,'2026-09-05','09:00:00','11:00:00','COMPLETADA'),(13,13,5,20,'2026-08-23','09:00:00','11:00:00','COMPLETADA'),(14,14,4,20,'2026-08-08','09:00:00','11:00:00','COMPLETADA'),(15,15,6,20,'2026-07-26','16:00:00','18:00:00','COMPLETADA'),(16,16,5,20,'2026-07-12','09:00:00','11:00:00','COMPLETADA'),(17,17,4,20,'2026-05-26','09:00:00','11:00:00','COMPLETADA'),(18,18,6,20,'2026-05-04','09:00:00','11:00:00','COMPLETADA'),(19,19,5,20,'2026-04-10','16:00:00','18:00:00','COMPLETADA'),(20,20,6,20,'2026-03-18','09:00:00','11:00:00','COMPLETADA'),(21,21,4,20,'2026-02-22','09:00:00','11:00:00','COMPLETADA'),(22,22,5,20,'2026-01-29','09:00:00','11:00:00','COMPLETADA'),(23,23,6,20,'2026-01-11','09:00:00','11:00:00','COMPLETADA'),(24,24,7,16,'2026-12-03','10:00:00','11:00:00','PROGRAMADA');
/*!40000 ALTER TABLE `citas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `clientes`
--

DROP TABLE IF EXISTS `clientes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `clientes` (
  `id_cliente` int NOT NULL,
  `telefono` varchar(20) NOT NULL,
  `direccion_principal` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id_cliente`),
  CONSTRAINT `fk_clientes_usuario` FOREIGN KEY (`id_cliente`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `clientes`
--

LOCK TABLES `clientes` WRITE;
/*!40000 ALTER TABLE `clientes` DISABLE KEYS */;
INSERT INTO `clientes` VALUES (2,'600111222',NULL),(3,'600333444',NULL),(16,'655200004',NULL),(17,'655200005',NULL),(18,'655200006',NULL),(19,'655200007',NULL),(20,'600555666',NULL);
/*!40000 ALTER TABLE `clientes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mensajes`
--

DROP TABLE IF EXISTS `mensajes`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `mensajes` (
  `id_mensaje` int NOT NULL AUTO_INCREMENT,
  `id_solicitud` int NOT NULL,
  `id_emisor` int NOT NULL,
  `id_receptor` int NOT NULL,
  `contenido` text NOT NULL,
  `leido` tinyint(1) NOT NULL DEFAULT '0',
  `fecha_envio` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_mensaje`),
  KEY `fk_msg_emisor` (`id_emisor`),
  KEY `fk_msg_receptor` (`id_receptor`),
  KEY `idx_msg_solicitud` (`id_solicitud`,`fecha_envio`),
  CONSTRAINT `fk_msg_emisor` FOREIGN KEY (`id_emisor`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE,
  CONSTRAINT `fk_msg_receptor` FOREIGN KEY (`id_receptor`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE,
  CONSTRAINT `fk_msg_solicitud` FOREIGN KEY (`id_solicitud`) REFERENCES `solicitudes_averia` (`id_solicitud`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mensajes`
--

LOCK TABLES `mensajes` WRITE;
/*!40000 ALTER TABLE `mensajes` DISABLE KEYS */;
INSERT INTO `mensajes` VALUES (1,4,16,7,'Hola, necesitas algun material mas?',1,'2026-12-02 19:39:56'),(2,4,7,16,'No me hace falta gracias por preguntar',1,'2026-12-02 19:40:52');
/*!40000 ALTER TABLE `mensajes` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notificaciones`
--

DROP TABLE IF EXISTS `notificaciones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notificaciones` (
  `id_notificacion` int NOT NULL AUTO_INCREMENT,
  `id_usuario` int NOT NULL,
  `titulo` varchar(150) NOT NULL,
  `mensaje` varchar(500) NOT NULL,
  `leida` tinyint(1) NOT NULL DEFAULT '0',
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_notificacion`),
  KEY `idx_notif_usuario` (`id_usuario`,`leida`),
  CONSTRAINT `fk_notif_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notificaciones`
--

LOCK TABLES `notificaciones` WRITE;
/*!40000 ALTER TABLE `notificaciones` DISABLE KEYS */;
INSERT INTO `notificaciones` VALUES (1,16,'Nuevo presupuesto recibido','Has recibido un presupuesto de 150.00 EUR para \"La cerradura de la puerta no abre\". Es válido durante 72 horas.',0,'2026-12-02 19:38:07'),(2,7,'PRIORITARIA: nueva cita confirmada','El cliente ha aceptado tu presupuesto para \"La cerradura de la puerta no abre\". Cita el 03/12/2026 de 10:00 a 11:00.',0,'2026-12-02 19:39:30'),(3,7,'Pago registrado','El cliente ha pagado 150,00 EUR por \"La cerradura de la puerta no abre\". El importe queda retenido. Al empezar la obra recibes un adelanto de 67,50 EUR y el resto cuando el cliente dé su conformidad.',0,'2026-12-02 19:39:30'),(4,7,'Mensaje nuevo','Pedro te ha enviado un mensaje sobre la solicitud \"La cerradura de la puerta no abre\".',0,'2026-12-02 19:39:56'),(5,16,'Mensaje nuevo','Antonio te ha enviado un mensaje sobre la solicitud \"La cerradura de la puerta no abre\".',0,'2026-12-02 19:40:52');
/*!40000 ALTER TABLE `notificaciones` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `pagos`
--

DROP TABLE IF EXISTS `pagos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `pagos` (
  `id_pago` int NOT NULL AUTO_INCREMENT,
  `id_presupuesto` int NOT NULL,
  `importe_bruto` decimal(8,2) NOT NULL,
  `comision_retenida` decimal(8,2) NOT NULL,
  `importe_neto_profesional` decimal(8,2) NOT NULL,
  `estado_pago` enum('RETENIDO','LIBERADO','REEMBOLSADO','EN_DISPUTA') DEFAULT 'RETENIDO',
  `importe_reembolsado` decimal(8,2) NOT NULL DEFAULT '0.00',
  `importe_adelanto` decimal(8,2) NOT NULL DEFAULT '0.00',
  `fecha_adelanto` timestamp NULL DEFAULT NULL,
  `fecha_pago` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_pago`),
  UNIQUE KEY `id_presupuesto` (`id_presupuesto`),
  CONSTRAINT `fk_pagos_presupuesto` FOREIGN KEY (`id_presupuesto`) REFERENCES `presupuestos` (`id_presupuesto`) ON DELETE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `pagos`
--

LOCK TABLES `pagos` WRITE;
/*!40000 ALTER TABLE `pagos` DISABLE KEYS */;
INSERT INTO `pagos` VALUES (1,1,182.50,18.25,164.25,'LIBERADO',0.00,82.12,'2026-11-30 08:30:00','2026-11-29 16:02:00'),(2,2,111.00,13.32,97.68,'LIBERADO',0.00,48.84,'2026-11-26 08:30:00','2026-11-24 16:06:00'),(3,3,80.00,8.00,72.00,'LIBERADO',0.00,36.00,'2026-11-21 15:30:00','2026-11-20 16:11:00'),(4,4,332.00,39.84,292.16,'LIBERADO',0.00,146.08,'2026-11-16 08:30:00','2026-11-13 16:16:00'),(5,5,115.00,11.50,103.50,'LIBERADO',0.00,51.75,'2026-11-10 08:30:00','2026-11-08 16:22:00'),(6,6,120.00,12.00,108.00,'LIBERADO',0.00,54.00,'2026-11-05 08:30:00','2026-11-01 16:27:00'),(7,7,154.00,18.48,135.52,'LIBERADO',0.00,67.76,'2026-10-28 15:30:00','2026-10-25 16:35:00'),(8,8,255.00,25.50,229.50,'LIBERADO',0.00,114.75,'2026-10-20 07:30:00','2026-10-18 15:43:00'),(9,9,110.00,11.00,99.00,'LIBERADO',0.00,49.50,'2026-10-11 07:30:00','2026-10-07 15:02:00'),(10,10,120.00,14.40,105.60,'LIBERADO',0.00,52.80,'2026-10-02 07:30:00','2026-09-29 15:11:00'),(11,11,92.50,9.25,83.25,'LIBERADO',0.00,41.62,'2026-09-19 14:30:00','2026-09-17 15:24:00'),(12,12,131.00,15.72,115.28,'LIBERADO',0.00,57.64,'2026-09-05 07:30:00','2026-09-01 15:38:00'),(13,13,250.00,25.00,225.00,'LIBERADO',0.00,112.50,'2026-08-23 07:30:00','2026-08-20 15:01:00'),(14,14,53.00,5.30,47.70,'LIBERADO',0.00,23.85,'2026-08-08 07:30:00','2026-08-06 15:16:00'),(15,15,184.00,22.08,161.92,'LIBERADO',0.00,80.96,'2026-07-26 14:30:00','2026-07-23 15:29:00'),(16,16,95.00,9.50,85.50,'LIBERADO',0.00,42.75,'2026-07-12 07:30:00','2026-07-08 15:43:00'),(17,17,190.00,19.00,171.00,'LIBERADO',0.00,85.50,'2026-05-26 07:30:00','2026-05-21 15:40:00'),(18,18,106.00,12.72,93.28,'LIBERADO',0.00,46.64,'2026-05-04 07:30:00','2026-04-30 15:12:00'),(19,19,105.00,10.50,94.50,'LIBERADO',0.00,47.25,'2026-04-10 14:30:00','2026-04-04 15:36:00'),(20,20,96.00,11.52,84.48,'LIBERADO',0.00,42.24,'2026-03-18 08:30:00','2026-03-13 16:09:00'),(21,21,67.50,6.75,60.75,'LIBERADO',0.00,30.37,'2026-02-22 08:30:00','2026-02-18 16:33:00'),(22,22,320.00,32.00,288.00,'LIBERADO',0.00,144.00,'2026-01-29 08:30:00','2026-01-23 16:07:00'),(23,23,114.00,13.68,100.32,'LIBERADO',0.00,50.16,'2026-01-11 08:30:00','2026-01-06 16:25:00'),(24,24,150.00,15.00,135.00,'RETENIDO',0.00,0.00,NULL,'2026-12-02 19:39:30');
/*!40000 ALTER TABLE `pagos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `presupuestos`
--

DROP TABLE IF EXISTS `presupuestos`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `presupuestos` (
  `id_presupuesto` int NOT NULL AUTO_INCREMENT,
  `id_solicitud` int NOT NULL,
  `id_profesional` int NOT NULL,
  `horas_estimadas` decimal(5,2) NOT NULL,
  `tarifa_hora_aplicada` decimal(8,2) NOT NULL,
  `coste_materiales` decimal(8,2) DEFAULT '0.00',
  `importe_total` decimal(8,2) NOT NULL,
  `comision_plataforma` decimal(8,2) NOT NULL,
  `descripcion` text,
  `estado_presupuesto` enum('EMITIDO','ACEPTADO','RECHAZADO','CADUCADO') DEFAULT 'EMITIDO',
  `fecha_emision` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_caducidad` timestamp NOT NULL,
  PRIMARY KEY (`id_presupuesto`),
  KEY `idx_presupuestos_solicitud` (`id_solicitud`),
  KEY `idx_presupuestos_profesional` (`id_profesional`),
  CONSTRAINT `fk_presupuestos_profesional` FOREIGN KEY (`id_profesional`) REFERENCES `profesionales` (`id_profesional`) ON DELETE RESTRICT,
  CONSTRAINT `fk_presupuestos_solicitud` FOREIGN KEY (`id_solicitud`) REFERENCES `solicitudes_averia` (`id_solicitud`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `presupuestos`
--

LOCK TABLES `presupuestos` WRITE;
/*!40000 ALTER TABLE `presupuestos` DISABLE KEYS */;
INSERT INTO `presupuestos` VALUES (1,12,4,2.50,35.00,95.00,182.50,18.25,NULL,'ACEPTADO','2026-11-29 11:02:00','2026-12-02 11:02:00'),(2,13,6,2.00,38.00,35.00,111.00,13.32,NULL,'ACEPTADO','2026-11-24 11:06:00','2026-11-27 11:06:00'),(3,14,5,1.50,40.00,20.00,80.00,8.00,NULL,'ACEPTADO','2026-11-20 11:11:00','2026-11-23 11:11:00'),(4,15,6,4.00,38.00,180.00,332.00,39.84,NULL,'ACEPTADO','2026-11-13 11:16:00','2026-11-16 11:16:00'),(5,16,4,2.00,35.00,45.00,115.00,11.50,NULL,'ACEPTADO','2026-11-08 11:22:00','2026-11-11 11:22:00'),(6,17,5,1.50,40.00,60.00,120.00,12.00,NULL,'ACEPTADO','2026-11-01 11:27:00','2026-11-04 11:27:00'),(7,18,6,3.00,38.00,40.00,154.00,18.48,NULL,'ACEPTADO','2026-10-25 11:35:00','2026-10-28 11:35:00'),(8,19,4,3.00,35.00,150.00,255.00,25.50,NULL,'ACEPTADO','2026-10-18 10:43:00','2026-10-21 10:43:00'),(9,20,5,2.00,40.00,30.00,110.00,11.00,NULL,'ACEPTADO','2026-10-07 10:02:00','2026-10-10 10:02:00'),(10,21,6,2.50,38.00,25.00,120.00,14.40,NULL,'ACEPTADO','2026-09-29 10:11:00','2026-10-02 10:11:00'),(11,22,4,1.50,35.00,40.00,92.50,9.25,NULL,'ACEPTADO','2026-09-17 10:24:00','2026-09-20 10:24:00'),(12,23,6,2.00,38.00,55.00,131.00,15.72,NULL,'ACEPTADO','2026-09-01 10:38:00','2026-09-04 10:38:00'),(13,24,5,3.50,40.00,110.00,250.00,25.00,NULL,'ACEPTADO','2026-08-20 10:01:00','2026-08-23 10:01:00'),(14,25,4,1.00,35.00,18.00,53.00,5.30,NULL,'ACEPTADO','2026-08-06 10:16:00','2026-08-09 10:16:00'),(15,26,6,3.00,38.00,70.00,184.00,22.08,NULL,'ACEPTADO','2026-07-23 10:29:00','2026-07-26 10:29:00'),(16,27,5,1.50,40.00,35.00,95.00,9.50,NULL,'ACEPTADO','2026-07-08 10:43:00','2026-07-11 10:43:00'),(17,28,4,3.00,35.00,85.00,190.00,19.00,NULL,'ACEPTADO','2026-05-21 10:40:00','2026-05-24 10:40:00'),(18,29,6,2.00,38.00,30.00,106.00,12.72,NULL,'ACEPTADO','2026-04-30 10:12:00','2026-05-03 10:12:00'),(19,30,5,1.50,40.00,45.00,105.00,10.50,NULL,'ACEPTADO','2026-04-04 10:36:00','2026-04-07 10:36:00'),(20,31,6,2.00,38.00,20.00,96.00,11.52,NULL,'ACEPTADO','2026-03-13 11:09:00','2026-03-16 11:09:00'),(21,32,4,1.50,35.00,15.00,67.50,6.75,NULL,'ACEPTADO','2026-02-18 11:33:00','2026-02-21 11:33:00'),(22,33,5,4.00,40.00,160.00,320.00,32.00,NULL,'ACEPTADO','2026-01-23 11:07:00','2026-01-26 11:07:00'),(23,34,6,3.00,38.00,0.00,114.00,13.68,NULL,'ACEPTADO','2026-01-06 11:25:00','2026-01-09 11:25:00'),(24,4,7,1.00,100.00,50.00,150.00,15.00,'Materiales:\n- Bombin Nuevo: 50,00 €','ACEPTADO','2026-12-02 19:38:07','2026-12-05 19:38:08');
/*!40000 ALTER TABLE `presupuestos` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `profesionales`
--

DROP TABLE IF EXISTS `profesionales`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `profesionales` (
  `id_profesional` int NOT NULL,
  `tarifa_hora_base` decimal(8,2) NOT NULL,
  `radio_cobertura_km` int NOT NULL DEFAULT '15',
  `codigo_postal_base` varchar(10) NOT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `puntuacion_media` decimal(3,2) DEFAULT '0.00',
  `estado_cuenta` enum('ACTIVO','CONGELADO_REVISION','BLOQUEADO') DEFAULT 'ACTIVO',
  `cancelaciones_semana` int DEFAULT '0',
  PRIMARY KEY (`id_profesional`),
  CONSTRAINT `fk_profesionales_usuario` FOREIGN KEY (`id_profesional`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `profesionales`
--

LOCK TABLES `profesionales` WRITE;
/*!40000 ALTER TABLE `profesionales` DISABLE KEYS */;
INSERT INTO `profesionales` VALUES (4,35.00,25,'41749','611222333',0.00,'ACTIVO',0),(5,40.00,25,'41010','622333444',0.00,'ACTIVO',0),(6,38.00,30,'41710','633444555',0.00,'ACTIVO',0),(7,36.00,25,'41740','644100004',0.00,'ACTIVO',0),(8,42.00,25,'41720','644100005',0.00,'ACTIVO',0),(9,34.00,25,'41730','644100006',0.00,'ACTIVO',0),(10,30.00,25,'41749','644100007',0.00,'ACTIVO',0),(11,39.00,25,'41005','644100008',0.00,'ACTIVO',0),(12,37.00,25,'41011','644100009',0.00,'ACTIVO',0),(13,44.00,25,'41010','644100010',0.00,'ACTIVO',0),(14,33.00,25,'41005','644100011',0.00,'ACTIVO',0),(15,31.00,25,'41011','644100012',0.00,'ACTIVO',0);
/*!40000 ALTER TABLE `profesionales` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reprogramaciones`
--

DROP TABLE IF EXISTS `reprogramaciones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reprogramaciones` (
  `id_reprogramacion` int NOT NULL AUTO_INCREMENT,
  `id_cita` int NOT NULL,
  `id_solicitud` int NOT NULL,
  `id_usuario` int NOT NULL,
  `rol_reprograma` enum('CLIENTE','PROFESIONAL') NOT NULL,
  `justificada` tinyint(1) NOT NULL DEFAULT '0',
  `motivo` varchar(255) DEFAULT NULL,
  `horas_antelacion` decimal(7,2) DEFAULT NULL,
  `fecha_anterior` date NOT NULL,
  `hora_inicio_anterior` time NOT NULL,
  `fecha_reprogramacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_reprogramacion`),
  KEY `fk_reprog_solicitud` (`id_solicitud`),
  KEY `idx_reprog_cita` (`id_cita`),
  KEY `idx_reprog_usuario_fecha` (`id_usuario`,`fecha_reprogramacion`),
  CONSTRAINT `fk_reprog_cita` FOREIGN KEY (`id_cita`) REFERENCES `citas` (`id_cita`) ON DELETE CASCADE,
  CONSTRAINT `fk_reprog_solicitud` FOREIGN KEY (`id_solicitud`) REFERENCES `solicitudes_averia` (`id_solicitud`) ON DELETE CASCADE,
  CONSTRAINT `fk_reprog_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reprogramaciones`
--

LOCK TABLES `reprogramaciones` WRITE;
/*!40000 ALTER TABLE `reprogramaciones` DISABLE KEYS */;
/*!40000 ALTER TABLE `reprogramaciones` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `solicitudes_averia`
--

DROP TABLE IF EXISTS `solicitudes_averia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `solicitudes_averia` (
  `id_solicitud` int NOT NULL AUTO_INCREMENT,
  `id_cliente` int NOT NULL,
  `id_vivienda` int NOT NULL,
  `id_categoria` int NOT NULL,
  `titulo` varchar(150) NOT NULL,
  `descripcion` text NOT NULL,
  `urgencia` enum('NORMAL','URGENTE_24H','EMERGENCIA') NOT NULL DEFAULT 'NORMAL',
  `estado_solicitud` enum('SOLICITUD_ABIERTA','PRESUPUESTADA','CITA_CONFIRMADA','EN_CAMINO','EN_PROCESO','PENDIENTE_REPUESTO','FINALIZADO','PAGADO','CANCELADO_CLIENTE','CANCELADO_PRO','EN_DISPUTA') DEFAULT 'SOLICITUD_ABIERTA',
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `fecha_actualizacion` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id_solicitud`),
  KEY `fk_solicitudes_cliente` (`id_cliente`),
  KEY `fk_solicitudes_vivienda` (`id_vivienda`),
  KEY `idx_solicitudes_estado` (`estado_solicitud`),
  KEY `idx_solicitudes_categoria` (`id_categoria`),
  KEY `idx_solicitudes_marketplace` (`estado_solicitud`,`id_categoria`,`urgencia`),
  CONSTRAINT `fk_solicitudes_categoria` FOREIGN KEY (`id_categoria`) REFERENCES `categorias_servicio` (`id_categoria`) ON DELETE RESTRICT,
  CONSTRAINT `fk_solicitudes_cliente` FOREIGN KEY (`id_cliente`) REFERENCES `clientes` (`id_cliente`) ON DELETE RESTRICT,
  CONSTRAINT `fk_solicitudes_vivienda` FOREIGN KEY (`id_vivienda`) REFERENCES `viviendas` (`id_vivienda`) ON DELETE RESTRICT
) ENGINE=InnoDB AUTO_INCREMENT=35 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `solicitudes_averia`
--

LOCK TABLES `solicitudes_averia` WRITE;
/*!40000 ALTER TABLE `solicitudes_averia` DISABLE KEYS */;
INSERT INTO `solicitudes_averia` VALUES (1,2,1,1,'Fuga de agua en baño principal','Sale agua de forma continua bajo el lavabo. He cerrado la llave de paso. El suelo está mojado.','EMERGENCIA','SOLICITUD_ABIERTA','2026-12-02 19:34:01',NULL),(2,2,2,2,'Salta el diferencial al encender el horno','Cada vez que enciendo el horno salta el diferencial de la cocina.','URGENTE_24H','SOLICITUD_ABIERTA','2026-12-02 19:34:01',NULL),(3,3,3,1,'Grifo de la cocina gotea','El grifo monomando de la cocina gotea aunque esté cerrado.','NORMAL','SOLICITUD_ABIERTA','2026-12-02 19:34:01',NULL),(4,16,4,3,'La cerradura de la puerta no abre','La llave entra pero no gira. Estoy fuera de casa y no puedo entrar.','EMERGENCIA','CITA_CONFIRMADA','2026-12-02 19:34:04','2026-12-02 19:39:30'),(5,16,4,4,'El aire acondicionado no enfría','El aparato del salón enciende y hace ruido pero sale aire caliente.','URGENTE_24H','SOLICITUD_ABIERTA','2026-12-02 19:34:04',NULL),(6,17,5,6,'Pintar el salón con manchas de humedad','Hay manchas negras en la pared del salón. Quiero tratarlas y pintar la sala entera.','NORMAL','SOLICITUD_ABIERTA','2026-12-02 19:34:05',NULL),(7,17,5,5,'Grieta en el tabique del pasillo','Ha salido una grieta larga en el tabique del pasillo y cada semana es más ancha.','NORMAL','SOLICITUD_ABIERTA','2026-12-02 19:34:05',NULL),(8,18,6,2,'Enchufes del dormitorio sin corriente','Ningún enchufe del dormitorio funciona. El resto de la casa tiene luz.','URGENTE_24H','SOLICITUD_ABIERTA','2026-12-02 19:34:05',NULL),(9,18,6,1,'La cisterna no para de cargar','La cisterna del baño se queda cargando todo el rato y se oye el agua.','NORMAL','SOLICITUD_ABIERTA','2026-12-02 19:34:05',NULL),(10,19,7,4,'La caldera no enciende','La caldera de gas da error al encender y no hay agua caliente ni calefacción.','URGENTE_24H','SOLICITUD_ABIERTA','2026-12-02 19:34:05',NULL),(11,19,7,3,'Cambiar el bombín tras perder las llaves','He perdido un juego de llaves y quiero cambiar el bombín de la puerta de entrada.','NORMAL','SOLICITUD_ABIERTA','2026-12-02 19:34:05',NULL),(12,20,8,1,'Cambio de cisterna del baño','Cambio de cisterna del baño. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-11-29 08:02:00','2026-12-01 11:00:00'),(13,20,9,2,'Enchufes de la cocina sin corriente','Enchufes de la cocina sin corriente. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-11-24 08:06:00','2026-11-27 11:00:00'),(14,20,13,1,'Atasco en el fregadero','Atasco en el fregadero. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-11-20 08:11:00','2026-11-22 11:00:00'),(15,20,8,2,'Cambio del cuadro eléctrico','Cambio del cuadro eléctrico. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-11-13 08:16:00','2026-11-17 11:00:00'),(16,20,11,1,'Fuga en la toma de la lavadora','Fuga en la toma de la lavadora. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-11-08 08:22:00','2026-11-11 11:00:00'),(17,20,14,1,'Cambio del grifo del lavabo','Cambio del grifo del lavabo. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-11-01 08:27:00','2026-11-06 11:00:00'),(18,20,12,2,'Instalación de lámparas en el salón','Instalación de lámparas en el salón. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-10-25 08:35:00','2026-10-29 11:00:00'),(19,20,9,1,'Termo eléctrico que pierde agua','Termo eléctrico que pierde agua. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-10-18 07:43:00','2026-10-21 10:00:00'),(20,20,13,1,'Revisión de las bajantes','Revisión de las bajantes. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-10-07 07:02:00','2026-10-12 10:00:00'),(21,20,8,2,'Diferencial que salta cuando llueve','Diferencial que salta cuando llueve. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-09-29 07:11:00','2026-10-03 10:00:00'),(22,20,10,1,'Cambio de la llave de paso','Cambio de la llave de paso. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-09-17 07:24:00','2026-09-20 10:00:00'),(23,20,11,2,'Punto de luz en la terraza','Punto de luz en la terraza. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-09-01 07:38:00','2026-09-06 10:00:00'),(24,20,14,1,'Fuga bajo el plato de ducha','Fuga bajo el plato de ducha. Reparación ya terminada y pagada.','EMERGENCIA','PAGADO','2026-08-20 07:01:00','2026-08-24 10:00:00'),(25,20,12,1,'Cambio del sifón de la cocina','Cambio del sifón de la cocina. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-08-06 07:16:00','2026-08-09 10:00:00'),(26,20,9,2,'Toma de tierra en el garaje','Toma de tierra en el garaje. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-07-23 07:29:00','2026-07-27 10:00:00'),(27,20,13,1,'Cisterna que no carga','Cisterna que no carga. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-07-08 07:43:00','2026-07-13 10:00:00'),(28,20,8,1,'Tubería rota en el patio','Tubería rota en el patio. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-05-21 07:40:00','2026-05-27 10:00:00'),(29,20,9,2,'Cambio de enchufes del dormitorio','Cambio de enchufes del dormitorio. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-04-30 07:12:00','2026-05-05 10:00:00'),(30,20,14,1,'Grifo de la bañera que gotea','Grifo de la bañera que gotea. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-04-04 07:36:00','2026-04-11 10:00:00'),(31,20,8,2,'Luces del pasillo que parpadean','Luces del pasillo que parpadean. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-03-13 08:09:00','2026-03-19 11:00:00'),(32,20,10,1,'Atasco en el inodoro','Atasco en el inodoro. Reparación ya terminada y pagada.','URGENTE_24H','PAGADO','2026-02-18 08:33:00','2026-02-23 11:00:00'),(33,20,13,1,'Cambio del calentador de gas','Cambio del calentador de gas. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-01-23 08:07:00','2026-01-30 11:00:00'),(34,20,12,2,'Revisión de la instalación eléctrica','Revisión de la instalación eléctrica. Reparación ya terminada y pagada.','NORMAL','PAGADO','2026-01-06 08:25:00','2026-01-12 11:00:00');
/*!40000 ALTER TABLE `solicitudes_averia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tokens_recuperacion`
--

DROP TABLE IF EXISTS `tokens_recuperacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tokens_recuperacion` (
  `id_token` int NOT NULL AUTO_INCREMENT,
  `id_usuario` int NOT NULL,
  `token_hash` varchar(255) NOT NULL,
  `fecha_expiracion` timestamp NOT NULL,
  `usado` tinyint(1) NOT NULL DEFAULT '0',
  `fecha_creacion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_token`),
  KEY `idx_token_usuario` (`id_usuario`),
  CONSTRAINT `fk_token_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuarios` (`id_usuario`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tokens_recuperacion`
--

LOCK TABLES `tokens_recuperacion` WRITE;
/*!40000 ALTER TABLE `tokens_recuperacion` DISABLE KEYS */;
/*!40000 ALTER TABLE `tokens_recuperacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuarios`
--

DROP TABLE IF EXISTS `usuarios`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuarios` (
  `id_usuario` int NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) NOT NULL,
  `apellidos` varchar(100) NOT NULL,
  `email` varchar(150) NOT NULL,
  `nif` varchar(15) DEFAULT NULL,
  `password_hash` varchar(255) NOT NULL,
  `rol` enum('CLIENTE','PROFESIONAL','ADMINISTRADOR') NOT NULL,
  `fecha_registro` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `activo` tinyint(1) DEFAULT '1',
  PRIMARY KEY (`id_usuario`),
  UNIQUE KEY `email` (`email`),
  UNIQUE KEY `uk_usuarios_nif` (`nif`),
  KEY `idx_usuarios_email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=21 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuarios`
--

LOCK TABLES `usuarios` WRITE;
/*!40000 ALTER TABLE `usuarios` DISABLE KEYS */;
INSERT INTO `usuarios` VALUES (1,'Lucía','Marín Vega','admin@localrepair.es',NULL,'$2a$12$bKoaKREMYC54BPJQ6Y853.Iirkf0p0j.PFDgdptktwBLFl1o1Du2a','ADMINISTRADOR','2026-12-02 19:34:00',1),(2,'Roberto','Fernández Ruiz','cliente@localrepair.es','11111111H','$2a$12$GthTet2y.dKAQR4yzCTZMupepIyiAC8WacojvPv2yKSvEnt2IX6Ua','CLIENTE','2026-12-02 19:34:00',1),(3,'Ana','Torres Gil','cliente2@localrepair.es','22222222J','$2a$12$BLExBSQQ8S/aWG3WCLzbJuv0tRp5beZH8mPMdlQmxP08LMPbdkaku','CLIENTE','2026-12-02 19:34:00',1),(4,'Juan','Pérez Soto','profesional@localrepair.es','33333333P','$2a$12$bC/RsarIL739UNpj5TBMs.0PGeeNxmHkaY4H6lk4w8bvq9MqsTSG2','PROFESIONAL','2026-12-02 19:34:00',1),(5,'Manuel','Gómez Lara','profesional2@localrepair.es','X1234567L','$2a$12$N08pX7uyt5vTUi0Sc/JGN.2t4Wb028Fg8wNKZwVmJS/gQwPHdwpQm','PROFESIONAL','2026-12-02 19:34:01',1),(6,'Sofía','Ruiz Mena','profesional3@localrepair.es','B12345674','$2a$12$ayH6YkySc83AKbXqK9gVGevMQ8tgWM3Cli448VdSuNH3JyUMSzzg2','PROFESIONAL','2026-12-02 19:34:01',1),(7,'Antonio','Vega Ruiz','profesional4@localrepair.es','50000004M','$2a$12$qtBq/A8P2RdLdYFW7.OVKOjMTrHFpjcXm2xC..yshfvjowRzQR85a','PROFESIONAL','2026-12-02 19:34:02',1),(8,'Rocío','Morales Cano','profesional5@localrepair.es','50000005Y','$2a$12$HchHbDS3a8ve1hWcQLKnYuimHnPVb/Ty..XC2unePNyqjH1c3yHwu','PROFESIONAL','2026-12-02 19:34:02',1),(9,'Francisco','Ortega Gil','profesional6@localrepair.es','50000006F','$2a$12$hORL0ruhO72U8TqRASqvwObYHs1rDIk2KOSqqKT0x4zZjEACQCJqy','PROFESIONAL','2026-12-02 19:34:02',1),(10,'Isabel','Navarro Prieto','profesional7@localrepair.es','50000007P','$2a$12$NZ7ke3q93IfRDFFQ7hqYueieI/6YkLSat0lzoaGKK6.jP8Jzlq0oS','PROFESIONAL','2026-12-02 19:34:02',1),(11,'Carlos','Romero Díaz','profesional8@localrepair.es','50000008D','$2a$12$EptH/Cz2sxvaXl5V7e7wyuyTyl1.TWoDGV9veYptztBhat9QHqfuu','PROFESIONAL','2026-12-02 19:34:03',1),(12,'Pilar','Jiménez Ramos','profesional9@localrepair.es','50000009X','$2a$12$k12DeHtACoM1gc5X1lOaTOXFew3QNY3KNSk9u9UazvUbsXMWsa8ca','PROFESIONAL','2026-12-02 19:34:03',1),(13,'David','Molina Serrano','profesional10@localrepair.es','50000010B','$2a$12$5v0J1LQS0TIOKbB9GBfa7OZLTool9.9LdzgzxOXDxQZhHjs/pj7qS','PROFESIONAL','2026-12-02 19:34:03',1),(14,'Laura','Castro Herrera','profesional11@localrepair.es','50000011N','$2a$12$en7Mi2QmonT1J0ghoB3r9en5Ir8KXAGh7BPtr77ASnjcKgLeL.vJS','PROFESIONAL','2026-12-02 19:34:04',1),(15,'Miguel','Ruiz Delgado','profesional12@localrepair.es','50000012J','$2a$12$aJB5Sx1IyaXT5l129nuEnOrdBPNLaKiaNynQrx3dPGgSlPzar8pyK','PROFESIONAL','2026-12-02 19:34:04',1),(16,'Pedro','Sánchez Lora','cliente4@localrepair.es','60000004L','$2a$12$mqnyT0bqnxEAHyxk0vPSEeQUyYT4Vkc7NOUpD4KhYE0AOTgP2OvUu','CLIENTE','2026-12-02 19:34:04',1),(17,'Elena','Muñoz Vidal','cliente5@localrepair.es','60000005C','$2a$12$6eKdGnbn9wI4D3PgkGSOduQ8ofZXlsuvKzEbQ5d2Y3u0Qz0BYbLUy','CLIENTE','2026-12-02 19:34:05',1),(18,'Javier','Herrero Campos','cliente6@localrepair.es','60000006K','$2a$12$1VbfLdU8.fLZnv3Ke.mZuOfGKZtKBKkgYAKNb/2FIlFDyGhfKzOc2','CLIENTE','2026-12-02 19:34:05',1),(19,'Marta','Iglesias Soler','cliente7@localrepair.es','60000007E','$2a$12$0DgcHbHCxx14C0kSTXoOUON0Xux4Bmmp3xLLXRiaeEAxopiplX9Ve','CLIENTE','2026-12-02 19:34:05',1),(20,'Carmen','Díaz Romero','cliente3@localrepair.es','44444444A','$2a$12$CgxgvCefuv/zqR5/fEj06eT1C9vnGQG15CjGgNgcf/4sxv/faXMOS','CLIENTE','2026-12-02 19:34:05',1);
/*!40000 ALTER TABLE `usuarios` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `valoraciones`
--

DROP TABLE IF EXISTS `valoraciones`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `valoraciones` (
  `id_valoracion` int NOT NULL AUTO_INCREMENT,
  `id_solicitud` int NOT NULL,
  `id_cliente` int NOT NULL,
  `id_profesional` int NOT NULL,
  `puntuacion` int NOT NULL,
  `comentario` text,
  `fecha_valoracion` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_valoracion`),
  UNIQUE KEY `id_solicitud` (`id_solicitud`),
  KEY `fk_valoraciones_cliente` (`id_cliente`),
  KEY `idx_valoraciones_profesional` (`id_profesional`,`fecha_valoracion`),
  CONSTRAINT `fk_valoraciones_cliente` FOREIGN KEY (`id_cliente`) REFERENCES `clientes` (`id_cliente`) ON DELETE RESTRICT,
  CONSTRAINT `fk_valoraciones_profesional` FOREIGN KEY (`id_profesional`) REFERENCES `profesionales` (`id_profesional`) ON DELETE RESTRICT,
  CONSTRAINT `fk_valoraciones_solicitud` FOREIGN KEY (`id_solicitud`) REFERENCES `solicitudes_averia` (`id_solicitud`) ON DELETE CASCADE,
  CONSTRAINT `valoraciones_chk_1` CHECK ((`puntuacion` between 1 and 5))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `valoraciones`
--

LOCK TABLES `valoraciones` WRITE;
/*!40000 ALTER TABLE `valoraciones` DISABLE KEYS */;
/*!40000 ALTER TABLE `valoraciones` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `viviendas`
--

DROP TABLE IF EXISTS `viviendas`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `viviendas` (
  `id_vivienda` int NOT NULL AUTO_INCREMENT,
  `id_cliente` int NOT NULL,
  `alias` varchar(50) NOT NULL,
  `direccion` varchar(255) NOT NULL,
  `codigo_postal` varchar(10) NOT NULL,
  `poblacion` varchar(100) NOT NULL,
  `notas_acceso` text,
  PRIMARY KEY (`id_vivienda`),
  KEY `idx_viviendas_cliente` (`id_cliente`),
  CONSTRAINT `fk_viviendas_cliente` FOREIGN KEY (`id_cliente`) REFERENCES `clientes` (`id_cliente`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `viviendas`
--

LOCK TABLES `viviendas` WRITE;
/*!40000 ALTER TABLE `viviendas` DISABLE KEYS */;
INSERT INTO `viviendas` VALUES (1,2,'Casa El Cuervo','C/ Real 12','41749','El Cuervo de Sevilla',NULL),(2,2,'Piso Lebrija','Av. Sevilla 45','41740','Lebrija',NULL),(3,3,'Piso Triana','C/ Pagés del Corro 3','41010','Sevilla',NULL),(4,16,'Casa Lebrija','C/ Tetuán 7','41740','Lebrija',NULL),(5,17,'Piso Utrera','Av. María Auxiliadora 18','41710','Utrera',NULL),(6,18,'Piso Nervión','C/ Eduardo Dato 40','41005','Sevilla',NULL),(7,19,'Piso Los Remedios','C/ Asunción 60','41011','Sevilla',NULL),(8,20,'Local Utrera','C/ Rodrigo Caro 8','41710','Utrera',NULL),(9,20,'Piso Lebrija Centro','C/ Corredera 21','41740','Lebrija',NULL),(10,20,'Casa Los Palacios','Av. de Utrera 14','41720','Los Palacios y Villafranca',NULL),(11,20,'Piso El Cuervo','C/ Arcos 5','41749','El Cuervo de Sevilla',NULL),(12,20,'Casa Las Cabezas','C/ Sevilla 30','41730','Las Cabezas de San Juan',NULL),(13,20,'Piso Nervión','C/ Luis Montoto 50','41005','Sevilla',NULL),(14,20,'Casa Los Remedios','C/ Asunción 22','41011','Sevilla',NULL);
/*!40000 ALTER TABLE `viviendas` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'localrepair_db'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed
