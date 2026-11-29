// ClinicFlow motion presets for `motion` (Framer Motion): npm i motion
// import { motion } from "motion/react";  <motion.div {...fadeUp} />
import type { Transition, Variants } from "motion/react";

export const ease = {
    flow: [0.22, 1, 0.36, 1] as const,
    inOut: [0.65, 0, 0.35, 1] as const,
    exit: [0.4, 0, 1, 1] as const,
    spring: [0.34, 1.56, 0.64, 1] as const,
};

export const duration = { instant: 0.08, fast: 0.14, base: 0.2, slow: 0.32, slower: 0.48 };

export const flow: Transition = { duration: duration.slow, ease: ease.flow };
export const spring: Transition = { type: "spring", stiffness: 520, damping: 32, mass: 0.8 };

/** Page / section enter */
export const fadeUp = {
    initial: { opacity: 0, y: 8 },
    animate: { opacity: 1, y: 0, transition: { duration: duration.slower, ease: ease.flow } },
    exit: { opacity: 0, y: -4, transition: { duration: duration.base, ease: ease.exit } },
};

/** Dialogs, popovers */
export const scaleIn = {
    initial: { opacity: 0, scale: 0.96 },
    animate: { opacity: 1, scale: 1, transition: flow },
    exit: { opacity: 0, scale: 0.98, transition: { duration: duration.base, ease: ease.exit } },
};

/** Mobile bottom sheet */
export const sheetUp = {
    initial: { y: "100%" },
    animate: { y: 0, transition: { duration: duration.slow, ease: ease.flow } },
    exit: { y: "100%", transition: { duration: duration.base, ease: ease.exit } },
};

/** Booking steps slide horizontally; pass direction 1 (next) or -1 (back) as `custom`. */
export const stepSlide: Variants = {
    enter: (dir: number) => ({ opacity: 0, x: dir * 24 }),
    center: { opacity: 1, x: 0, transition: flow },
    exit: (dir: number) => ({ opacity: 0, x: dir * -24, transition: { duration: duration.base, ease: ease.exit } }),
};

/** Lists & slot grids: wrap in <motion.div variants={stagger} initial="hidden" animate="show"> */
export const stagger: Variants = { hidden: {}, show: { transition: { staggerChildren: 0.025 } } };
export const staggerItem: Variants = {
    hidden: { opacity: 0, y: 8 },
    show: { opacity: 1, y: 0, transition: flow },
};

/** Selected slot / day / service check */
export const selectPop = { scale: [0.92, 1.04, 1], transition: { duration: duration.slow, ease: ease.spring } };

/** Press feedback for any tappable */
export const press = { whileTap: { scale: 0.97 }, transition: { duration: duration.fast } };

/** Layout-animated indicator for tabs / segmented control: <motion.span layoutId="seg-ink" transition={inkTransition} /> */
export const inkTransition: Transition = { type: "spring", stiffness: 480, damping: 38 };
