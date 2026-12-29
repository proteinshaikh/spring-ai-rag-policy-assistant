/** On a phone, the animation and the slides become reels: full screen, one swipe for each step. */
export const reel = matchMedia('(max-width: 760px) and (min-height: 480px)')

/** The last page that has reached the middle of the screen. */
export const pageInView = (scroller: HTMLElement, pages: HTMLElement[]) => {
  const { top, height } = scroller.getBoundingClientRect()
  return Math.max(0, pages.findLastIndex((page) => page.getBoundingClientRect().top <= top + height / 2))
}
