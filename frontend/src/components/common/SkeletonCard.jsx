function SkeletonCard({ count = 6, colClass = 'col-12 col-md-6 col-lg-4' }) {
  return (
    <div className="row g-4" aria-hidden="true">
      {Array.from({ length: count }).map((_, idx) => (
        <div className={colClass} key={idx}>
          <div className="qb-card p-0 overflow-hidden h-100">
            <div className="qb-skeleton" style={{ height: '180px', borderRadius: 0 }} />
            <div className="p-3">
              <div className="qb-skeleton mb-2" style={{ height: '20px', width: '70%' }} />
              <div className="qb-skeleton mb-3" style={{ height: '14px', width: '45%' }} />
              <div className="qb-skeleton mb-2" style={{ height: '12px', width: '100%' }} />
              <div className="qb-skeleton mb-3" style={{ height: '12px', width: '80%' }} />
              <div className="qb-skeleton" style={{ height: '40px', width: '100%' }} />
            </div>
          </div>
        </div>
      ))}
    </div>
  )
}

export default SkeletonCard
