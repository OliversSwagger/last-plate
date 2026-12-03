import * as React from "react";
import { cn } from "@/lib/utils";

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "default" | "destructive" | "outline" | "secondary" | "ghost" | "link";
  size?: "default" | "sm" | "lg" | "icon";
}

// Colours come from the Community Garden tokens in styles/index.css.
// default = primary action (Spruce with white text), secondary = secondary action or highlight
// (Carrot with Ink text, used sparingly; also the button to use on dark Spruce surfaces),
// outline = neutral action on a light surface. Carrot never carries white text.
const variantClasses: Record<NonNullable<ButtonProps["variant"]>, string> = {
  default: "border border-primary bg-primary text-primary-foreground shadow-sm hover:bg-primary-hover",
  destructive: "bg-destructive text-destructive-foreground shadow-sm hover:bg-destructive/90",
  outline: "border border-primary bg-card text-primary shadow-sm hover:bg-accent hover:text-accent-foreground",
  secondary: "border border-foreground/15 bg-secondary text-secondary-foreground shadow-sm hover:bg-secondary-hover",
  ghost: "text-primary hover:bg-accent hover:text-accent-foreground",
  link: "text-link underline underline-offset-4 hover:text-foreground",
};

const sizeClasses: Record<NonNullable<ButtonProps["size"]>, string> = {
  default: "h-9 px-4 py-2",
  sm: "h-8 rounded-md px-3 text-xs",
  lg: "h-10 rounded-md px-8",
  icon: "h-9 w-9",
};

const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant = "default", size = "default", ...props }, ref) => {
    return (
      <button
        ref={ref}
        className={cn(
          "inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-md text-sm font-medium transition-colors",
          "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background",
          "disabled:pointer-events-none disabled:opacity-50 disabled:shadow-none",
          variantClasses[variant],
          sizeClasses[size],
          className
        )}
        {...props}
      />
    );
  }
);
Button.displayName = "Button";

export { Button };
