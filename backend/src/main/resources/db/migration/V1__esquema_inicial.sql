-- Esquema de M.A.G.I tal y como estaba en producción antes de usar Flyway.
-- En esa base NO se ejecuta (baseline); sirve para crear bases nuevas.


CREATE FUNCTION public.autogenera_ausencias(p_grace interval DEFAULT '00:05:00'::interval, p_plantilla text DEFAULT '366781135'::text) RETURNS integer
    LANGUAGE plpgsql
    AS $$
DECLARE
  v_ahora   time without time zone;
  rec_abs   RECORD;
  v_count   integer := 0;
BEGIN
  v_ahora := timezone('Europe/Madrid', now())::time;

  FOR rec_abs IN
    SELECT id_ausencia
      FROM public.ausencies
     WHERE fecha_ausencia = CURRENT_DATE
       AND NOT EXISTS (
         SELECT 1
           FROM public.ausencies_sessio s
          WHERE s.id_ausencia = public.ausencies.id_ausencia
            AND s.id_sessio   = 91
       )
  LOOP
    IF EXISTS (
      SELECT 1
        FROM public.sessions_horari sh
       WHERE sh.id_sessio    = 91
         AND v_ahora        >= sh.hora_desde + p_grace
    ) THEN
      INSERT INTO public.ausencies_sessio(id_ausencia, id_sessio)
      VALUES (rec_abs.id_ausencia, 91)
      ON CONFLICT DO NOTHING;
      v_count := v_count + 1;
    END IF;
  END LOOP;

  RETURN v_count;
END;
$$;

CREATE FUNCTION public.autogenera_registro_ausencias(p_grace interval DEFAULT '00:05:00'::interval, p_plantilla text DEFAULT '366781135'::text) RETURNS integer
    LANGUAGE plpgsql
    AS $$
DECLARE
  v_now       time   := timezone('Europe/Madrid', now())::time;
  v_dow       integer:= EXTRACT(dow FROM timezone('Europe/Madrid', now()))::int;
  v_dia       text;
  rec         RECORD;
  v_ausencia  integer;
  v_count     integer:= 0;
BEGIN
  v_dia := CASE v_dow
    WHEN 0 THEN 'Domingo'
    WHEN 1 THEN 'Lunes'
    WHEN 2 THEN 'Martes'
    WHEN 3 THEN 'Miércoles'
    WHEN 4 THEN 'Jueves'
    WHEN 5 THEN 'Viernes'
    WHEN 6 THEN 'Sábado'
  END;

  FOR rec IN
    SELECT ds.id_docent,
           d.document    AS docente_dni,
           ds.id_sessio,
           sh.hora_desde
      FROM public.docent_sessio ds
      JOIN public.sessions_horari sh
        ON sh.id_sessio = ds.id_sessio
      JOIN public.docent d
        ON d.id_docent = ds.id_docent
     WHERE sh.plantilla   = p_plantilla
       AND sh.dia_setmana = v_dia
       AND (sh.hora_desde + p_grace) <= v_now
       AND NOT EXISTS (
         SELECT 1
           FROM public.guardies g
          WHERE g.id_sessio     = ds.id_sessio
            AND g.fecha_guardia = CURRENT_DATE
       )
       AND NOT EXISTS (
         SELECT 1
           FROM public.fichajes f
          WHERE f.usuario_id   = d.document
            AND f.fecha        = CURRENT_DATE
            AND f.hora_inicio <= sh.hora_desde + p_grace
       )
  LOOP
    SELECT a.id_ausencia
      INTO v_ausencia
      FROM public.ausencies a
     WHERE a.id_docent      = rec.id_docent
       AND a.fecha_ausencia = CURRENT_DATE
     LIMIT 1;

    IF NOT FOUND THEN
      INSERT INTO public.ausencies(id_docent, fecha_ausencia, is_full_day)
      VALUES (rec.id_docent, CURRENT_DATE, FALSE)
      RETURNING id_ausencia INTO v_ausencia;
    END IF;

    INSERT INTO public.ausencies_sessio(id_ausencia, id_sessio)
    VALUES (v_ausencia, rec.id_sessio)
    ON CONFLICT DO NOTHING;

    v_count := v_count + 1;
  END LOOP;

  RETURN v_count;
END;
$$;

CREATE FUNCTION public.check_guardia_tiempo() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
  v_fin       time;
  v_now_time  time := timezone('Europe/Madrid', now())::time;
  v_now_date  date := timezone('Europe/Madrid', now())::date;
BEGIN
  SELECT sh.hora_fins
    INTO v_fin
    FROM public.sessions_horari AS sh
   WHERE sh.id_sessio = NEW.id_sessio;

  IF NEW.fecha_guardia = v_now_date
     AND v_now_time > v_fin
  THEN
    RAISE EXCEPTION 'No se puede asignar guardia: la sesión % finalizó a las %', 
      NEW.id_sessio, v_fin
    USING ERRCODE = '22023';  
  END IF;

  RETURN NEW;
END;
$$;

CREATE FUNCTION public.crea_guardia_desde_ausencia(p_ausencia integer) RETURNS void
    LANGUAGE plpgsql
    AS $$
DECLARE
  v_s        record;
  v_doc      int;
  v_date     date;
  v_now_date date := timezone('Europe/Madrid', now())::date;
  v_now_time time := timezone('Europe/Madrid', now())::time;
BEGIN
 
  SELECT id_docent, fecha_ausencia
    INTO v_doc, v_date
    FROM public.ausencies
   WHERE id_ausencia = p_ausencia;

  FOR v_s IN
    SELECT aus.id_sessio
      FROM public.ausencies_sessio AS aus
      JOIN public.sessions_horari AS sh
        ON aus.id_sessio = sh.id_sessio
     WHERE aus.id_ausencia = p_ausencia
       AND (
       
         v_date > v_now_date
         OR
       
         (v_date = v_now_date AND sh.hora_fins > v_now_time)
       )
  LOOP
    INSERT INTO public.guardies
      (docent_assignat, docent_absent, id_sessio, fecha_guardia)
    VALUES
      (NULL, v_doc, v_s.id_sessio, v_date)
    ON CONFLICT DO NOTHING;
  END LOOP;
END;
$$;

CREATE FUNCTION public.revoca_ausencia() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
  UPDATE public.ausencies
     SET anulada = true
   WHERE id_docent = NEW.id_docent
     AND fecha_ausencia = NEW.fecha
     AND anulada = false;
  RETURN NEW;
END;
$$;

CREATE FUNCTION public.sync_docent_usuario() RETURNS trigger
    LANGUAGE plpgsql
    AS $_$
BEGIN
  INSERT INTO usuarios(dni, nombre, password, rol)
    VALUES (
      NEW.document,
      COALESCE(NEW.nom,'') || ' ' || COALESCE(NEW.cognom1,''),
      '!',
      'DOCENT'
    )
  ON CONFLICT (dni) DO UPDATE
    SET nombre = EXCLUDED.nombre;
  RETURN NEW;
END;
$_$;

CREATE FUNCTION public.usuarios_to_docent() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
  IF NEW.rol = 'PROFESOR' THEN
    INSERT INTO docent (document, nom, cognom1, username, password_hash, rol)
      VALUES (
        NEW.dni,
        split_part(NEW.nombre,' ',1),
        split_part(NEW.nombre,' ',2),
        NEW.dni,
        NEW.password,
        NEW.rol
      )
    ON CONFLICT (document) DO NOTHING;
  END IF;
  RETURN NEW;
END;
$$;

CREATE TABLE public.aula (
    id_aula integer NOT NULL,
    nombre character varying(50) NOT NULL
);

CREATE SEQUENCE public.aula_id_aula_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.aula_id_aula_seq OWNED BY public.aula.id_aula;

CREATE TABLE public.ausencies (
    id_ausencia integer NOT NULL,
    id_docent integer NOT NULL,
    fecha_ausencia date NOT NULL,
    is_full_day boolean DEFAULT false
);

CREATE SEQUENCE public.ausencies_id_ausencia_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.ausencies_id_ausencia_seq OWNED BY public.ausencies.id_ausencia;

CREATE TABLE public.ausencies_sessio (
    id_ausencia integer NOT NULL,
    id_sessio integer NOT NULL
);

CREATE TABLE public.docent (
    id_docent integer NOT NULL,
    document character varying(50),
    nom character varying(100),
    cognom1 character varying(100),
    cognom2 character varying(100),
    tipus_doc character varying(50),
    sexe character varying(10),
    data_ingres date,
    hores_lloc integer,
    hores_dedicades integer,
    data_naix date,
    ensenyament character varying(100),
    organisme character varying(100),
    username character varying(50) NOT NULL,
    password_hash character varying(255) NOT NULL,
    rol character varying(50)
);

CREATE SEQUENCE public.docent_id_docent_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.docent_id_docent_seq OWNED BY public.docent.id_docent;

CREATE TABLE public.docent_sessio (
    id_asignacion integer NOT NULL,
    id_docent integer NOT NULL,
    id_sessio integer NOT NULL,
    ocupacion character varying(100)
);

CREATE SEQUENCE public.docent_sessio_id_asignacion_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.docent_sessio_id_asignacion_seq OWNED BY public.docent_sessio.id_asignacion;

CREATE TABLE public.fichaje (
    id bigint NOT NULL,
    dni character varying(10) NOT NULL,
    fecha_hora timestamp without time zone NOT NULL,
    tipo character varying(3) NOT NULL,
    CONSTRAINT fichaje_tipo_check CHECK (((tipo)::text = ANY (ARRAY[('IN'::character varying)::text, ('OUT'::character varying)::text])))
);

CREATE SEQUENCE public.fichaje_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.fichaje_id_seq OWNED BY public.fichaje.id;

CREATE TABLE public.fichajes (
    id bigint NOT NULL,
    fecha date NOT NULL,
    hora_fin time(6) without time zone,
    hora_inicio time(6) without time zone,
    usuario_id character varying(12) NOT NULL,
    total interval DEFAULT '00:00:00'::interval NOT NULL
);

ALTER TABLE public.fichajes ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.fichajes_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);

CREATE TABLE public.grupo (
    id_grupo integer NOT NULL,
    nombre character varying(50) NOT NULL,
    etapa character varying(20),
    curso character varying(10)
);

CREATE SEQUENCE public.grupo_id_grupo_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.grupo_id_grupo_seq OWNED BY public.grupo.id_grupo;

CREATE TABLE public.guardies (
    id_guardia integer NOT NULL,
    docent_assignat integer NOT NULL,
    docent_absent integer NOT NULL,
    id_sessio integer NOT NULL,
    fecha_guardia date NOT NULL
);

CREATE SEQUENCE public.guardies_id_guardia_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.guardies_id_guardia_seq OWNED BY public.guardies.id_guardia;

CREATE TABLE public.sessions_horari (
    id_sessio integer NOT NULL,
    plantilla character varying(50),
    dia_setmana character varying(20),
    sessio_ordre integer,
    hora_desde time without time zone,
    hora_fins time without time zone,
    id_aula integer,
    id_grupo integer
);

CREATE SEQUENCE public.sessions_horari_id_sessio_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;

ALTER SEQUENCE public.sessions_horari_id_sessio_seq OWNED BY public.sessions_horari.id_sessio;

CREATE TABLE public.usuarios (
    dni character varying(12) NOT NULL,
    nombre character varying(60),
    password character varying(72),
    rol character varying(20)
);

CREATE VIEW public.vw_faltas AS
 SELECT a.id_ausencia,
    asx.id_sessio,
    a.fecha_ausencia AS fecha,
    a.id_docent AS id_docente,
    TRIM(BOTH FROM (((((COALESCE(d.nom, ''::character varying))::text || ' '::text) || (COALESCE(d.cognom1, ''::character varying))::text) || ' '::text) || (COALESCE(d.cognom2, ''::character varying))::text)) AS docente,
    g.id_guardia,
    g.docent_assignat,
    TRIM(BOTH FROM (((((COALESCE(da.nom, ''::character varying))::text || ' '::text) || (COALESCE(da.cognom1, ''::character varying))::text) || ' '::text) || (COALESCE(da.cognom2, ''::character varying))::text)) AS docente_guardia,
    sh.id_grupo,
    gr.nombre AS grupo,
    sh.hora_desde,
    sh.hora_fins
   FROM ((((((public.ausencies a
     JOIN public.ausencies_sessio asx ON ((asx.id_ausencia = a.id_ausencia)))
     JOIN public.sessions_horari sh ON ((sh.id_sessio = asx.id_sessio)))
     JOIN public.docent d ON ((d.id_docent = a.id_docent)))
     LEFT JOIN public.grupo gr ON ((gr.id_grupo = sh.id_grupo)))
     LEFT JOIN public.guardies g ON (((g.docent_absent = a.id_docent) AND (g.id_sessio = asx.id_sessio) AND (g.fecha_guardia = a.fecha_ausencia))))
     LEFT JOIN public.docent da ON ((da.id_docent = g.docent_assignat)));

CREATE VIEW public.vw_faltas_resumen AS
 SELECT (date_trunc('month'::text, (a.fecha_ausencia)::timestamp with time zone))::date AS mes,
    a.id_docent AS id_docente,
    count(asx.id_sessio) AS sesiones_faltadas,
    count(g.id_guardia) AS sesiones_cubiertas
   FROM ((public.ausencies a
     LEFT JOIN public.ausencies_sessio asx ON ((asx.id_ausencia = a.id_ausencia)))
     LEFT JOIN public.guardies g ON (((g.docent_absent = a.id_docent) AND (g.id_sessio = asx.id_sessio) AND (g.fecha_guardia = a.fecha_ausencia))))
  GROUP BY ((date_trunc('month'::text, (a.fecha_ausencia)::timestamp with time zone))::date), a.id_docent;

CREATE VIEW public.vw_horario_docente_sesion AS
 SELECT sh.id_sessio AS id_sesion,
    sh.plantilla,
    sh.dia_setmana AS dia_semana,
    sh.sessio_ordre AS orden_sesion,
    sh.hora_desde,
    sh.hora_fins AS hora_hasta,
    ds.id_docent AS id_docente,
    concat(d.nom, ' ', d.cognom1, ' ', d.cognom2) AS nombre_docente,
    ds.ocupacion
   FROM ((public.sessions_horari sh
     JOIN public.docent_sessio ds ON ((ds.id_sessio = sh.id_sessio)))
     JOIN public.docent d ON ((d.id_docent = ds.id_docent)));

ALTER TABLE ONLY public.aula ALTER COLUMN id_aula SET DEFAULT nextval('public.aula_id_aula_seq'::regclass);

ALTER TABLE ONLY public.ausencies ALTER COLUMN id_ausencia SET DEFAULT nextval('public.ausencies_id_ausencia_seq'::regclass);

ALTER TABLE ONLY public.docent ALTER COLUMN id_docent SET DEFAULT nextval('public.docent_id_docent_seq'::regclass);

ALTER TABLE ONLY public.docent_sessio ALTER COLUMN id_asignacion SET DEFAULT nextval('public.docent_sessio_id_asignacion_seq'::regclass);

ALTER TABLE ONLY public.fichaje ALTER COLUMN id SET DEFAULT nextval('public.fichaje_id_seq'::regclass);

ALTER TABLE ONLY public.grupo ALTER COLUMN id_grupo SET DEFAULT nextval('public.grupo_id_grupo_seq'::regclass);

ALTER TABLE ONLY public.guardies ALTER COLUMN id_guardia SET DEFAULT nextval('public.guardies_id_guardia_seq'::regclass);

ALTER TABLE ONLY public.sessions_horari ALTER COLUMN id_sessio SET DEFAULT nextval('public.sessions_horari_id_sessio_seq'::regclass);

ALTER TABLE ONLY public.aula
    ADD CONSTRAINT aula_pkey PRIMARY KEY (id_aula);

ALTER TABLE ONLY public.ausencies
    ADD CONSTRAINT ausencies_pkey PRIMARY KEY (id_ausencia);

ALTER TABLE ONLY public.ausencies_sessio
    ADD CONSTRAINT ausencies_sessio_pkey PRIMARY KEY (id_ausencia, id_sessio);

ALTER TABLE ONLY public.ausencies_sessio
    ADD CONSTRAINT ausencies_sessio_uniq UNIQUE (id_ausencia, id_sessio);

ALTER TABLE ONLY public.docent
    ADD CONSTRAINT docent_document_key UNIQUE (document);

ALTER TABLE ONLY public.docent
    ADD CONSTRAINT docent_pkey PRIMARY KEY (id_docent);

ALTER TABLE ONLY public.docent_sessio
    ADD CONSTRAINT docent_sessio_pkey PRIMARY KEY (id_asignacion);

ALTER TABLE ONLY public.docent
    ADD CONSTRAINT docent_username_key UNIQUE (username);

ALTER TABLE ONLY public.fichaje
    ADD CONSTRAINT fichaje_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.fichajes
    ADD CONSTRAINT fichajes_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.grupo
    ADD CONSTRAINT grupo_nombre_key UNIQUE (nombre);

ALTER TABLE ONLY public.grupo
    ADD CONSTRAINT grupo_pkey PRIMARY KEY (id_grupo);

ALTER TABLE ONLY public.guardies
    ADD CONSTRAINT guardies_pkey PRIMARY KEY (id_guardia);

ALTER TABLE ONLY public.guardies
    ADD CONSTRAINT guardies_uniq UNIQUE (docent_absent, id_sessio, fecha_guardia);

ALTER TABLE ONLY public.sessions_horari
    ADD CONSTRAINT sessions_horari_pkey PRIMARY KEY (id_sessio);

ALTER TABLE ONLY public.sessions_horari
    ADD CONSTRAINT sessions_horari_uniq UNIQUE (plantilla, dia_setmana, sessio_ordre);

ALTER TABLE ONLY public.sessions_horari
    ADD CONSTRAINT sessions_horari_uniq_pl_dia_ordre UNIQUE (plantilla, dia_setmana, sessio_ordre);

ALTER TABLE ONLY public.guardies
    ADD CONSTRAINT uq_guardies_sessio_fecha UNIQUE (id_sessio, fecha_guardia);

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_pkey PRIMARY KEY (dni);

CREATE UNIQUE INDEX ausencies_unq ON public.ausencies USING btree (id_docent, fecha_ausencia);

CREATE UNIQUE INDEX docent_document_idx ON public.docent USING btree (document);

CREATE UNIQUE INDEX docent_sessio_uidx ON public.docent_sessio USING btree (id_docent, id_sessio);

CREATE INDEX idx_ausencies_fecha_docent ON public.ausencies USING btree (fecha_ausencia, id_docent);

CREATE INDEX idx_fichaje_dni_fecha ON public.fichaje USING btree (dni, fecha_hora);

CREATE INDEX idx_sessions_horari_horas ON public.sessions_horari USING btree (hora_desde, hora_fins);

CREATE UNIQUE INDEX sessions_horari_uniq_idx ON public.sessions_horari USING btree (plantilla, dia_setmana, sessio_ordre);

CREATE TRIGGER tr_revoca_ausencia AFTER INSERT ON public.fichaje FOR EACH ROW WHEN (((new.tipo)::text = 'entrada'::text)) EXECUTE FUNCTION public.revoca_ausencia();

CREATE TRIGGER trg_check_tiempo_guardia BEFORE INSERT ON public.guardies FOR EACH ROW EXECUTE FUNCTION public.check_guardia_tiempo();

CREATE TRIGGER trg_sync_docent_usuario BEFORE INSERT OR UPDATE ON public.docent FOR EACH ROW EXECUTE FUNCTION public.sync_docent_usuario();

CREATE TRIGGER trg_usuarios_docent AFTER INSERT ON public.usuarios FOR EACH ROW EXECUTE FUNCTION public.usuarios_to_docent();

ALTER TABLE ONLY public.guardies
    ADD CONSTRAINT fk_absent FOREIGN KEY (docent_absent) REFERENCES public.docent(id_docent);

ALTER TABLE ONLY public.guardies
    ADD CONSTRAINT fk_assignat FOREIGN KEY (docent_assignat) REFERENCES public.docent(id_docent);

ALTER TABLE ONLY public.ausencies_sessio
    ADD CONSTRAINT fk_ausencia FOREIGN KEY (id_ausencia) REFERENCES public.ausencies(id_ausencia);

ALTER TABLE ONLY public.docent_sessio
    ADD CONSTRAINT fk_docent FOREIGN KEY (id_docent) REFERENCES public.docent(id_docent);

ALTER TABLE ONLY public.ausencies
    ADD CONSTRAINT fk_docent_ausencia FOREIGN KEY (id_docent) REFERENCES public.docent(id_docent);

ALTER TABLE ONLY public.docent
    ADD CONSTRAINT fk_docent_usuario FOREIGN KEY (document) REFERENCES public.usuarios(dni) ON UPDATE CASCADE ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;

ALTER TABLE ONLY public.fichaje
    ADD CONSTRAINT fk_fichaje_usuario FOREIGN KEY (dni) REFERENCES public.usuarios(dni);

ALTER TABLE ONLY public.guardies
    ADD CONSTRAINT fk_guardia_sessio FOREIGN KEY (id_sessio) REFERENCES public.sessions_horari(id_sessio);

ALTER TABLE ONLY public.docent_sessio
    ADD CONSTRAINT fk_sessio FOREIGN KEY (id_sessio) REFERENCES public.sessions_horari(id_sessio);

ALTER TABLE ONLY public.ausencies_sessio
    ADD CONSTRAINT fk_sessio_ausencia FOREIGN KEY (id_sessio) REFERENCES public.sessions_horari(id_sessio);

ALTER TABLE ONLY public.fichajes
    ADD CONSTRAINT fkslqvgdm6c5cpah6og36heklt3 FOREIGN KEY (usuario_id) REFERENCES public.usuarios(dni);

ALTER TABLE ONLY public.sessions_horari
    ADD CONSTRAINT sessions_horari_id_aula_fkey FOREIGN KEY (id_aula) REFERENCES public.aula(id_aula);

ALTER TABLE ONLY public.sessions_horari
    ADD CONSTRAINT sessions_horari_id_grupo_fkey FOREIGN KEY (id_grupo) REFERENCES public.grupo(id_grupo);

