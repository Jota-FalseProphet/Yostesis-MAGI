-- Centro inventado para desarrollar y hacer demos. Solo se carga con el perfil «dev».
INSERT INTO grupo (nombre, etapa, curso) VALUES
  ('1º ESO A','ESO','1'), ('2º ESO B','ESO','2'), ('3º ESO A','ESO','3'), ('4º ESO C','ESO','4'),
  ('1º BACH A','BACH','1'), ('2º BACH B','BACH','2'), ('1º DAM','FP','1'), ('2º DAW','FP','2');
INSERT INTO aula (nombre) SELECT 'Aula ' || n FROM generate_series(101, 108) n;

-- Contraseña de todas las cuentas de demo: magi-demo
INSERT INTO usuarios (dni, nombre, password, rol) VALUES ('admin', 'Dirección', '!', 'ADMIN');
INSERT INTO docent (document, nom, cognom1, username, password_hash, rol)
SELECT '0000000' || chr(48 + (n % 10)) || chr(64 + n), nombre, apellido, 'demo' || n, '!', 'DOCENT'
FROM (VALUES (1,'Lucía','Ferrer'), (2,'Marc','Soler'), (3,'Nadia','Haddad'), (4,'Pablo','Iborra'),
             (5,'Elena','Ruiz'), (6,'Andreu','Pons'), (7,'Carmen','Vidal'), (8,'Hugo','Navarro'),
             (9,'Irene','Costa'), (10,'Samir','Alaoui'), (11,'Marta','Gil'), (12,'Joan','Ribes'),
             (13,'Noa','Campos'), (14,'Víctor','Lozano'), (15,'Aitana','Mora'), (16,'Diego','Serra')) t(n, nombre, apellido);
UPDATE usuarios SET password = '$2a$10$uwJvNoW7ThpNAdZIe/i3d.QDW4EIs0y4HKyQ2xZnhR1.sOtaeW8Uy';

INSERT INTO sessions_horari (plantilla, dia_setmana, sessio_ordre, hora_desde, hora_fins, id_aula, id_grupo)
SELECT 'DEMO-' || g.id_grupo, dia, orden, hora, hora + interval '55 minutes', a.id_aula, g.id_grupo
FROM (SELECT id_grupo, row_number() OVER (ORDER BY id_grupo) n FROM grupo) g
JOIN (SELECT id_aula, row_number() OVER (ORDER BY id_aula) n FROM aula) a USING (n)
CROSS JOIN unnest(ARRAY['L','M','X','J','V']) dia
CROSS JOIN (VALUES (1, time '08:00'), (2, '08:55'), (3, '09:50'), (4, '11:15'), (5, '12:10'), (6, '13:05')) h(orden, hora);

-- Reparto sin solapes: a una misma hora cada grupo tiene un docente distinto.
INSERT INTO docent_sessio (id_docent, id_sessio, ocupacion)
SELECT d.id_docent, s.id_sessio, 'Clase'
FROM (SELECT *, dense_rank() OVER (ORDER BY id_grupo) g FROM sessions_horari) s
JOIN (SELECT id_docent, row_number() OVER (ORDER BY id_docent) - 1 n FROM docent) d
  ON d.n = (s.g + s.sessio_ordre * 3 + strpos('LMXJV', s.dia_setmana)) % 16;
