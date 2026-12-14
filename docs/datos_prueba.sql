-- ============================================================================
-- Script de carga de datos de prueba — Sistema de Gestión Militar
-- Base de datos: db_ejercito
-- Contraseña de todos los usuarios de prueba: 12345 (hash BCrypt)
-- Usa INSERT IGNORE para poder ejecutarse sobre una base ya inicializada
-- por DataInitializer o por db_ejercito.sql sin errores de clave duplicada.
-- ============================================================================

USE `db_ejercito`;

-- 1. CUARTELES
INSERT IGNORE INTO `cuartel` (`id`, `nombre_cuartel`, `ubicacion`, `estado`) VALUES
(1, 'Cuartel General San Martín de Guemes', 'Buenos Aires - Campo de Mayo', 1),
(2, 'Brigada de Montaña V', 'Salta - San Lorenzo', 1),
(3, 'Base Antártica Esperanza', 'Antártida Argentina', 1),
(10, 'Regimiento de Infantería 1 Patricios', 'Palermo, CABA', 1),
(11, 'Guarnición Militar Córdoba', 'La Calera, Córdoba', 1),
(12, 'Base Naval Puerto Belgrano', 'Punta Alta, Buenos Aires', 1);

-- 2. COMPAÑÍAS
INSERT IGNORE INTO `compania` (`id`, `actividad_principal`, `estado`) VALUES
(1, 'Operaciones Especiales y Tácticas', 1),
(2, 'Logística, Intendencia y Abastecimiento', 1),
(3, 'Telecomunicaciones y Ciberdefensa', 1),
(10, 'Ingeniería de Combate y Zapadores', 1),
(11, 'Sanidad Militar y Evacuación', 1),
(12, 'Reconocimiento y Exploración Terrestre', 1);

-- 3. RELACIÓN N:M CUARTEL <-> COMPAÑÍA
INSERT IGNORE INTO `cuartel_compania` (`id_cuartel`, `id_compania`) VALUES
(1, 1), (1, 2), (1, 3),
(2, 1), (2, 2), (2, 12),
(3, 3),
(10, 1), (10, 11),
(11, 2), (11, 10),
(12, 3), (12, 12);

-- 4. CUERPOS DEL EJÉRCITO
INSERT IGNORE INTO `cuerpo` (`id`, `denominacion_cuerpo`, `estado`) VALUES
(1, 'Infantería', 1),
(2, 'Caballería Blindada', 1),
(3, 'Comunicaciones e Inteligencia', 1),
(10, 'Artillería de Campaña', 1),
(11, 'Ingenieros', 1),
(12, 'Aviación de Ejército', 1);

-- 5. SERVICIOS MILITARES (rango: 1=Soldado/Básico, 2=Suboficial/Operativo, 3=Oficial/Comando)
INSERT IGNORE INTO `servicios` (`id`, `nombre_servicio`, `descripcion_servicio`, `rango`, `estado`) VALUES
(1, 'Guardia de Puertas Nocturnas', 'Custodia perimetral nocturna del puesto principal', 3, 1),
(2, 'Mantenimiento de Armamento', 'Limpieza e inspección de fusiles y pertrechos tácticos', 2, 1),
(3, 'Patrulla Fronteriza', 'Ronda motorizada en el sector asignado', 3, 1),
(4, 'Operador de Radio y Comunicaciones', 'Monitoreo continuo de frecuencias de enlace militar', 2, 1),
(5, 'Supervisión General de Guardia', 'Control de relevos y novedades diarias en el cuartel', 1, 1),
(10, 'Guardia de Prevención Diurna', 'Control de ingresos y egresos en puesto de guardia principal', 1, 1),
(11, 'Mantenimiento de Instalaciones', 'Orden, limpieza y acondicionamiento de barracas y patio de armas', 1, 1),
(12, 'Coordinación Logística de Suministros', 'Control de inventario, raciones y vehículos de transporte', 2, 1),
(13, 'Planificación de Operaciones Tácticas', 'Dirección estratégica y coordinación de despliegues inter-cuartel', 3, 1);

-- 6. USUARIOS DE PRUEBA (Contraseña para todos: 12345)
-- Roles base creados por DataInitializer: 1 = ROLE_OFICIAL, 2 = ROLE_SUBOFICIAL, 3 = ROLE_SOLDADO
INSERT IGNORE INTO `usuario` (`id`, `nombre`, `apellido`, `email`, `contrasenia`, `id_compania`, `id_cuartel`, `id_cuerpo`, `id_rol`, `estado`) VALUES
(10, 'Carlos',   'Belgrano',   'coronel@defensa.gob.ar',   '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 1,  10, 1,  1, 1),
(11, 'Julieta',  'Azurduy',    'capitan@defensa.gob.ar',   '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 10, 11, 10, 1, 1),
(12, 'Roberto',  'Cabral',     'sargento1@defensa.gob.ar', '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 2,  10, 1,  2, 1),
(13, 'Mariana',  'Gómez',      'sargento2@defensa.gob.ar', '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 11, 11, 11, 2, 1),
(14, 'Diego',    'Sosa',       'cabo1@defensa.gob.ar',     '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 12, 12, 2,  2, 1),
(15, 'Matías',   'Fernández',  'soldado4@defensa.gob.ar',  '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 1,  10, 1,  3, 1),
(16, 'Valentín', 'Acosta',     'soldado5@defensa.gob.ar',  '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 10, 11, 10, 3, 1),
(17, 'Nicolás',  'Herrera',    'soldado6@defensa.gob.ar',  '$2a$10$HX9EP3uCNFtGsdz5OWi6BexeZf6Mw7RPXdya41pwOsn5iNQeJE/XO', 12, 12, 12, 3, 1);

-- 7. HISTORIAL DE SERVICIOS ASIGNADOS / REALIZADOS
INSERT IGNORE INTO `realiza_servicio` (`id`, `fecha_realizacion`, `observaciones`, `realizado`, `id_servicio`, `id_usuario`, `estado`) VALUES
(10, '2026-12-10', 'Planificación anual de maniobras en guarnición', b'1', 13, 10, 1),
(11, '2026-12-12', 'Revisión de suministros de la compañía',         b'1', 12, 12, 1),
(12, '2026-12-14', 'Control de enlace satelital en base',            b'0', 4,  14, 1),
(13, '2026-12-14', 'Guardia matutina en portón norte',               b'1', 10, 15, 1),
(14, '2026-12-15', 'Acondicionamiento de sector de barracas',        b'0', 11, 15, 1),
(15, '2026-12-15', 'Guardia de prevención turno tarde',              b'0', 10, 16, 1),
(16, '2026-12-16', 'Mantenimiento general de parque automotor',      b'0', 11, 17, 1);
