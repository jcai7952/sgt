interface LoadingSkeletonProps {
  /** 骨架屏数量 */
  count?: number;
  /** 展示模式：card（商品卡片）| detail（详情页） */
  mode?: 'card' | 'detail';
}

function CardSkeleton() {
  return (
    <div className="bg-white rounded-xl p-3 animate-pulse">
      <div className="w-full aspect-square bg-gray-200 rounded-lg mb-3" />
      <div className="h-4 bg-gray-200 rounded w-3/4 mb-2" />
      <div className="h-4 bg-gray-200 rounded w-1/2" />
    </div>
  );
}

function DetailSkeleton() {
  return (
    <div className="max-w-6xl mx-auto animate-pulse p-8">
      <div className="flex gap-8">
        <div className="w-[450px] h-[450px] bg-gray-200 rounded-2xl" />
        <div className="flex-1 space-y-4">
          <div className="h-8 bg-gray-200 rounded w-3/4" />
          <div className="h-6 bg-gray-200 rounded w-1/4" />
          <div className="h-20 bg-gray-200 rounded" />
          <div className="h-12 bg-gray-200 rounded w-1/2" />
        </div>
      </div>
    </div>
  );
}

export default function LoadingSkeleton({ count = 8, mode = 'card' }: LoadingSkeletonProps) {
  if (mode === 'detail') {
    return <DetailSkeleton />;
  }

  return (
    <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
      {Array.from({ length: count }).map((_, i) => (
        <CardSkeleton key={i} />
      ))}
    </div>
  );
}
