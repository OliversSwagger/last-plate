import { cn } from "@/lib/utils";

interface LogoMarkProps {
  /** "light" for white and Oat surfaces, "dark" for the Spruce navbar and other dark sections. */
  variant?: "light" | "dark";
  className?: string;
}

/**
 * The Last Plate mark: a plate seen from above with a leaf in the well and a Carrot highlight on the
 * rim. It is decorative: it always sits next to the "Last Plate" name, so it is hidden from screen
 * readers. Colours come from the Community Garden tokens in styles/index.css.
 *
 * The same artwork, with fixed colours, is public/favicon.svg.
 */
export function LogoMark({ variant = "light", className }: LogoMarkProps) {
  const dark = variant === "dark";
  const rim = dark ? "fill-oat" : "fill-spruce";
  const well = dark ? "fill-spruce" : "fill-white";
  const vein = dark ? "stroke-oat" : "stroke-spruce";
  const sunGap = dark ? "stroke-spruce" : "stroke-white";

  return (
    <svg viewBox="0 0 64 64" aria-hidden="true" focusable="false" className={cn("shrink-0", className)}>
      {/* Plate seen from above */}
      <circle cx="32" cy="32" r="27" className={rim} />
      <circle cx="32" cy="32" r="19.5" className={well} />
      {/* Leaf growing in the well, with its vein */}
      <g transform="rotate(30 32 32)">
        <path d="M32 17 C42 24 43 37 32 47 C21 37 22 24 32 17 Z" className="fill-leaf" />
        <path d="M32 46 L32 25" fill="none" strokeWidth="2" strokeLinecap="round" className={vein} />
      </g>
      {/* Carrot highlight on the rim */}
      <circle cx="50" cy="14" r="5.5" strokeWidth="2" className={cn("fill-carrot", sunGap)} />
    </svg>
  );
}
