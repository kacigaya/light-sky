"use client";

import { useEffect, useRef } from "react";

type Props = { src: string; poster: string; width: number; height: number; label: string };

export function Demo({ src, poster, width, height, label }: Props) {
  const video = useRef<HTMLVideoElement>(null);

  useEffect(() => {
    if (!matchMedia("(prefers-reduced-motion: reduce)").matches) video.current?.play().catch(() => {});
  }, []);

  return (
    <video
      ref={video}
      className="demo-video"
      src={src}
      poster={poster}
      width={width}
      height={height}
      aria-label={label}
      controls
      muted
      loop
      playsInline
      preload="metadata"
    />
  );
}
