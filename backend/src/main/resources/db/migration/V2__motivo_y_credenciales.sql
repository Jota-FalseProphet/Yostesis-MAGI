-- El código guardaba un motivo que la tabla no tenía: registrar una ausencia fallaba siempre.
ALTER TABLE public.ausencies ADD COLUMN IF NOT EXISTS motivo varchar(30) NOT NULL DEFAULT 'OTROS';

-- Dar de alta un docente creaba su usuario con una contraseña conocida por todos. Ahora nace sin
-- contraseña válida ('!' no es un hash) y la pone un administrador.
CREATE OR REPLACE FUNCTION public.sync_docent_usuario() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
  INSERT INTO public.usuarios(dni, nombre, password, rol)
    VALUES (NEW.document, left(concat_ws(' ', NEW.nom, NEW.cognom1, NEW.cognom2), 60), '!', 'DOCENT')
  ON CONFLICT (dni) DO UPDATE SET nombre = EXCLUDED.nombre;
  RETURN NEW;
END;
$$;

-- La ficha del docente ya no guarda una copia del hash.
CREATE OR REPLACE FUNCTION public.usuarios_to_docent() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
  IF NEW.rol = 'PROFESOR' THEN
    INSERT INTO public.docent (document, nom, username, password_hash, rol)
      VALUES (NEW.dni, NEW.nombre, NEW.dni, '!', NEW.rol)
    ON CONFLICT (document) DO NOTHING;
  END IF;
  RETURN NEW;
END;
$$;

CREATE INDEX IF NOT EXISTS idx_fichajes_usuario_fecha ON public.fichajes (usuario_id, fecha);
CREATE INDEX IF NOT EXISTS idx_guardies_fecha ON public.guardies (fecha_guardia);

-- La comprobación de que la clase no ha terminado la hace ahora el backend, con su propio reloj.
DROP TRIGGER IF EXISTS trg_check_tiempo_guardia ON public.guardies;
