import { useState, type ReactNode } from 'react';

interface ContextualBannerProps {
  imageSrc: string;
  eyebrow?: string;
  title: string;
  description?: string;
  actions?: ReactNode;
  className?: string;
}

export function ContextualBanner({
  imageSrc,
  eyebrow,
  title,
  description,
  actions,
  className = '',
}: ContextualBannerProps) {
  const [imageFailed, setImageFailed] = useState(false);

  return (
    <section
      className={`relative mb-6 overflow-hidden rounded-2xl border border-primary-dark/20 bg-sidebar text-sidebar-text shadow-xs ${className}`}
    >
      {!imageFailed && (
        <img
          src={imageSrc}
          alt=""
          aria-hidden="true"
          loading="lazy"
          onError={() => setImageFailed(true)}
          className="absolute inset-0 h-full w-full object-cover object-center"
        />
      )}

      <div
        aria-hidden="true"
        className="absolute inset-0 bg-gradient-to-r from-sidebar/90 via-primary-dark/78 to-primary/58"
      />

      <div className="relative z-10 flex flex-col gap-4 px-5 py-5 sm:flex-row sm:items-end sm:justify-between sm:px-7 sm:py-6">
        <div className="max-w-2xl">
          {eyebrow && (
            <p className="text-[11px] font-semibold uppercase tracking-widest text-accent">
              {eyebrow}
            </p>
          )}
          <h1 className="mt-1 text-xl font-bold tracking-tight text-white sm:text-2xl">{title}</h1>
          {description && (
            <p className="mt-1.5 text-sm leading-relaxed text-primary-light/90">{description}</p>
          )}
        </div>
        {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
      </div>
    </section>
  );
}
