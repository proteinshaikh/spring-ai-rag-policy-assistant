// Sun behind two leaves: "komorebi" is Japanese for sunlight through leaves.
// Decorative: the bank name is always next to it.
export function Logo() {
    return (
        <svg className="logo" viewBox="0 0 32 32" aria-hidden="true">
            <circle cx="16" cy="11" r="7" fill="currentColor"/>
            <path d="M15 29C5 28 2 21 3 13c8 0 13 6 12 16Z" fill="var(--bright)"/>
            <path d="M17 29c10-1 13-8 12-16-8 0-13 6-12 16Z" fill="var(--bright)"/>
        </svg>
    )
}
