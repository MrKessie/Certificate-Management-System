import { useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';

const ANIMATION_MS = 220;

/**
 * Panel that slides in from the right edge, driven by React state.
 * Closes with Escape, the close button or a click on the backdrop. Focus moves into the panel
 * when it opens and goes back to the element that opened it when it closes.
 * size: '' (480px) or 'lg' (720px). Full width on phones.
 */
export default function Drawer({ show, title, onClose, children, size = '' }) {
  const [mounted, setMounted] = useState(show);
  const [open, setOpen] = useState(false);
  const panelRef = useRef(null);
  const openerRef = useRef(null);

  // Mount, then add the open class on the next frame so the slide-in animates; on close, slide out then unmount
  useEffect(() => {
    if (show) {
      openerRef.current = document.activeElement;
      setMounted(true);
      const frame = requestAnimationFrame(() => requestAnimationFrame(() => setOpen(true)));
      return () => cancelAnimationFrame(frame);
    }
    setOpen(false);
    const timer = setTimeout(() => {
      setMounted(false);
      openerRef.current?.focus?.();
    }, ANIMATION_MS);
    return () => clearTimeout(timer);
  }, [show]);

  useEffect(() => {
    if (!show) return undefined;
    const onKey = (e) => {
      // Escape closes the drawer, unless an alert is showing or a dropdown inside used it to close its menu
      if (e.key === 'Escape' && !e.defaultPrevented
          && !document.querySelector('.swal2-container, .cms-select__menu')) onClose();
      if (e.key === 'Tab') trapFocus(e, panelRef.current);
    };
    document.addEventListener('keydown', onKey);
    document.body.classList.add('drawer-open');
    return () => {
      document.removeEventListener('keydown', onKey);
      document.body.classList.remove('drawer-open');
    };
  }, [show, onClose]);

  // Put focus on the first field once the panel is in place
  useEffect(() => {
    if (!open) return;
    const first = panelRef.current?.querySelector('.drawer-body input:not([type=hidden]), .drawer-body select, .drawer-body textarea');
    (first || panelRef.current)?.focus();
  }, [open]);

  if (!mounted) return null;

  return createPortal(
    <div className={`drawer-root ${open ? 'is-open' : ''}`}>
      <div className="drawer-backdrop" onMouseDown={onClose} />
      <aside ref={panelRef} className={`drawer-panel ${size === 'lg' ? 'drawer-lg' : ''}`}
             role="dialog" aria-modal="true" aria-labelledby="drawer-title" tabIndex={-1}>
        <header className="drawer-header">
          <h2 id="drawer-title" className="drawer-title">{title}</h2>
          <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />
        </header>
        <div className="drawer-body">{children}</div>
      </aside>
    </div>,
    document.body,
  );
}

function trapFocus(e, panel) {
  if (!panel) return;
  const focusable = [...panel.querySelectorAll('a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])')];
  if (focusable.length === 0) return;
  const first = focusable[0];
  const last = focusable[focusable.length - 1];
  if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
  else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
}
