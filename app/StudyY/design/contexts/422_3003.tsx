const assetPathPrefix = "https://www.figma.com/api/mcp/asset/7b875d84-3cdf-4a90-af2b-1585b1fe98e7";
const imgIconThungRac = `${assetPathPrefix}/5a0bb.svg`;
const imgIconShare = `${assetPathPrefix}/da219.svg`;
const imgIconHome = `${assetPathPrefix}/75325.svg`;
const imgStar = `${assetPathPrefix}/f9035.svg`;
const imgLine = `${assetPathPrefix}/66ef5.svg`;
const imgChecklistClipboard = `${assetPathPrefix}/614b6.svg`;
const imgIconGroupLucideUsers = `${assetPathPrefix}/282a9.svg`;

type ComponentDanhSachDDaLamProps = {
  className?: string;
  state?: "Default" | "Swipe_Left" | "Deleted";
};

function ComponentDanhSachDDaLam({ className, state = "Default" }: ComponentDanhSachDDaLamProps) {
  if (state === "Swipe_Left") {
    return (
      <div className={className || "h-[252px] relative w-[345px]"} data-node-id="422:4037" data-name="State=Swipe_Left">
        <div className="absolute cursor-pointer h-[74px] left-0 top-0 w-[345px]" data-node-id="422:4038" data-name="Item 1 Wrapper">
          <button className="absolute bg-[#ef4444] block h-[74px] left-[255px] overflow-clip rounded-[14px] top-0 w-[90px]" data-node-id="422:4039" data-name="Action / Xóa (Đỏ)">
            <div className="absolute h-[38px] left-[30px] top-[18px] w-[30px]" data-node-id="422:4040" data-name="Icon / Thùng rác">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconThungRac} />
            </div>
          </button>
          <button className="absolute bg-white block border border-[#e8edf5] border-solid h-[74px] left-[-95px] overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:4045" data-name="Card / Item 1">
            <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4046" data-name="Accent" />
            <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:4047">
              Mạng máy tính
            </p>
            <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:4048">
              42/50 đúng · 84%
            </p>
            <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4050" data-name="Icon / Share">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
            </div>
          </button>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[86px] w-[345px]" data-node-id="422:4053" data-name="Card / Item 2">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4054" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:4055">
            Cơ sở dữ liệu
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:4056">
            46/50 đúng · 92%
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4058" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[172px] w-[345px]" data-node-id="422:4061" data-name="Card / Item 3">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4062" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:4063">
            Android cơ bản
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:4064">
            39/50 đúng · 78%
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4066" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
      </div>
    );
  }
  if (state === "Deleted") {
    return (
      <button className={className || "block cursor-pointer h-[252px] relative w-[345px]"} data-node-id="422:4069" data-name="State=Deleted">
        <div className="absolute h-[74px] left-[-360px] opacity-0 top-0 w-[345px]" data-node-id="422:4070" data-name="Item 1 Wrapper">
          <div className="absolute bg-[#ef4444] h-[74px] left-[255px] overflow-clip rounded-[14px] top-0 w-[90px]" data-node-id="422:4071" data-name="Action / Xóa (Đỏ)">
            <div className="absolute h-[38px] left-[30px] top-[18px] w-[30px]" data-node-id="422:4072" data-name="Icon / Thùng rác">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconThungRac} />
            </div>
          </div>
          <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:4077" data-name="Card / Item 1">
            <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4078" data-name="Accent" />
            <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:4079">
              Mạng máy tính
            </p>
            <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:4080">
              42/50 đúng · 84%
            </p>
            <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4082" data-name="Icon / Share">
              <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
            </div>
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:4085" data-name="Card / Item 2">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4086" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:4087">
            Cơ sở dữ liệu
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:4088">
            46/50 đúng · 92%
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4090" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[86px] w-[345px]" data-node-id="422:4093" data-name="Card / Item 3">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4094" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] text-left top-[15px] whitespace-nowrap" data-node-id="422:4095">
            Android cơ bản
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] text-left top-[39px] whitespace-nowrap" data-node-id="422:4096">
            39/50 đúng · 78%
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4098" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
      </button>
    );
  }
  return (
    <div className={className || "h-[252px] relative w-[345px]"} data-node-id="422:4005" data-name="State=Default">
      <div className="absolute h-[74px] left-0 top-0 w-[345px]" data-node-id="422:4006" data-name="Item 1 Wrapper">
        <div className="absolute bg-[#ef4444] h-[74px] left-[255px] opacity-0 overflow-clip rounded-[14px] top-0 w-[90px]" data-node-id="422:4007" data-name="Action / Xóa (Đỏ)">
          <div className="absolute h-[38px] left-[30px] top-[18px] w-[30px]" data-node-id="422:4008" data-name="Icon / Thùng rác">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconThungRac} />
          </div>
        </div>
        <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-0 w-[345px]" data-node-id="422:4013" data-name="Card / Item 1">
          <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4014" data-name="Accent" />
          <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:4015">
            Mạng máy tính
          </p>
          <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:4016">
            42/50 đúng · 84%
          </p>
          <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4018" data-name="Icon / Share">
            <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
          </div>
        </div>
      </div>
      <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[86px] w-[345px]" data-node-id="422:4021" data-name="Card / Item 2">
        <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4022" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:4023">
          Cơ sở dữ liệu
        </p>
        <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:4024">
          46/50 đúng · 92%
        </p>
        <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4026" data-name="Icon / Share">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
        </div>
      </div>
      <div className="absolute bg-white border border-[#e8edf5] border-solid h-[74px] left-0 overflow-clip rounded-[16px] shadow-[0px_2px_8px_0px_rgba(31,41,59,0.04)] top-[172px] w-[345px]" data-node-id="422:4029" data-name="Card / Item 3">
        <div className="absolute bg-[#4f45e5] h-[42px] left-[11px] rounded-[2px] top-[15px] w-[3.5px]" data-node-id="422:4030" data-name="Accent" />
        <p className="[word-break:break-word] absolute font-['Inter:Semi_Bold'] font-semibold leading-[normal] left-[23px] not-italic text-[#1f1c4a] text-[15px] top-[15px] whitespace-nowrap" data-node-id="422:4031">
          Android cơ bản
        </p>
        <p className="[word-break:break-word] absolute font-['Inter:Regular'] font-normal leading-[normal] left-[23px] not-italic text-[#63738c] text-[12px] top-[39px] whitespace-nowrap" data-node-id="422:4032">
          39/50 đúng · 78%
        </p>
        <div className="absolute h-[24px] left-[300px] top-[24px] w-[32px]" data-node-id="422:4034" data-name="Icon / Share">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconShare} />
        </div>
      </div>
    </div>
  );
}

export default function Screen403DaLam() {
  return (
    <div className="bg-[#f6f8fd] relative size-full" data-node-id="422:3003" data-name="SCREEN 4 | 03 • Đã làm">
      <div className="absolute bg-[#edebff] left-[330px] rounded-[20px] size-[40px] top-[49px]" data-node-id="422:3004" data-name="Avatar / open profile" />
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[350px] text-[#6158ef] text-[14px] text-center top-[60px] w-[38px]" data-node-id="422:3005" style={{ fontVariationSettings: '"wdth" 100' }}>
        ĐN
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[26px] leading-[normal] left-[24px] text-[#19243e] text-[22px] top-[54px] w-[292px]" data-node-id="422:3006" style={{ fontVariationSettings: '"wdth" 100' }}>
        Đã làm
      </p>
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal h-[14px] leading-[normal] left-[24px] text-[12px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[94px] w-[342px]" data-node-id="422:3007" style={{ fontVariationSettings: '"wdth" 100' }}>
        Lịch sử và kết quả bài làm
      </p>
      <div className="absolute bg-white border border-[#e5eaf3] border-solid h-[48px] left-[24px] rounded-[13px] top-[135px] w-[345px]" data-node-id="422:3008" data-name="Search tests" />
      <p className="[word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[41px] text-[14px] text-[color:var(--color\/text\/muted,#5f6b84)] top-[152px] w-[294px]" data-node-id="422:3009" style={{ fontVariationSettings: '"wdth" 100' }}>
        Tìm theo tên hoặc mã đề...
      </p>
      <a className="absolute bg-white block border border-[#e5eaf3] border-solid cursor-pointer h-[26px] left-[24px] overflow-clip rounded-[13px] top-[201px] w-[96px]" data-node-id="422:3010" data-name="Pill Khám phá">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[13px] leading-[normal] left-[47px] text-[11px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[4px] w-[90px]" data-node-id="422:3011" style={{ fontVariationSettings: '"wdth" 100' }}>
          Khám phá
        </p>
      </a>
      <a className="absolute bg-white block border border-[#e5eaf3] border-solid cursor-pointer h-[26px] left-[131px] overflow-clip rounded-[13px] top-[201px] w-[100px]" data-node-id="422:3012" data-name="Pill Bài của tôi">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[13px] leading-[normal] left-[49px] text-[11px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[4px] w-[94px]" data-node-id="422:3013" style={{ fontVariationSettings: '"wdth" 100' }}>
          Bài của tôi
        </p>
      </a>
      <div className="absolute bg-[#edebff] h-[26px] left-[239px] overflow-clip rounded-[13px] top-[201px] w-[94px]" data-node-id="422:3014" data-name="Pill Đã làm">
        <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Medium'] font-medium h-[13px] leading-[normal] left-[47px] text-[#6158ef] text-[11px] text-center top-[5px] w-[88px]" data-node-id="422:3015" style={{ fontVariationSettings: '"wdth" 100' }}>
          Đã làm
        </p>
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold h-[19px] leading-[normal] left-[24px] text-[#19243e] text-[16px] top-[267px] w-[342px]" data-node-id="422:3016" style={{ fontVariationSettings: '"wdth" 100' }}>
        Bài đã làm
      </p>
      <div className="absolute bg-white h-[74px] left-0 top-[778px] w-[393px]" data-node-id="422:3017" data-name="BOTTOM NAV • 4 mục" />
      <div className="absolute bg-[#e5eaf3] h-px left-0 top-[778px] w-[393px]" data-node-id="422:3018" data-name="Rectangle" />
      <div className="absolute left-[37px] size-[24px] top-[789.5px]" data-node-id="422:3019" data-name="Icon / home">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconHome} />
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[49px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:3021" style={{ fontVariationSettings: '"wdth" 100' }}>
        Trang chủ
      </p>
      <div className="absolute left-[135px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:3022" data-name="Icon / library">
        <div className="absolute contents left-[1.53px] top-0" data-node-id="422:3023" data-name="Flashcard / Custom icon">
          <div className="absolute border-[0.461px] border-black border-solid h-[20.31px] left-[1.53px] pointer-events-none rounded-[1.85px] top-[3.69px] w-[12.92px]" data-node-id="422:3024" data-name="Rectangle">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.85px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.85px_0.277px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute border-[0.461px] border-black border-solid h-[20.31px] left-[1.53px] pointer-events-none rounded-[1.85px] top-[3.69px] w-[12.92px]" data-node-id="422:3025" data-name="Rectangle">
            <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.85px]" />
            <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.85px_1.85px_rgba(0,0,0,0.2)]" />
          </div>
          <div className="absolute flex h-[22.245px] items-center justify-center left-[2.63px] top-[0.88px] w-[16.251px]" data-node-id="422:3026">
            <div className="flex-none rotate-10">
              <div className="border-[0.461px] border-black border-solid h-[20.31px] pointer-events-none relative rounded-[1.85px] w-[12.92px]" data-name="Rectangle">
                <div aria-hidden className="absolute bg-[#d9d9d9] inset-0 rounded-[1.85px]" />
                <div className="absolute inset-0 rounded-[inherit] shadow-[inset_-0.923px_0.923px_1.85px_0.277px_rgba(0,0,0,0.2)]" />
              </div>
            </div>
          </div>
          <div className="absolute flex h-[23.504px] items-center justify-center left-[3.37px] top-0 w-[19.087px]" data-node-id="422:3027">
            <div className="flex-none rotate-20">
              <div className="bg-[#d9d9d9] border-[0.461px] border-black border-solid h-[20.31px] relative rounded-[1.85px] w-[12.92px]" data-name="Rectangle" />
            </div>
          </div>
          <div className="absolute flex items-center justify-center left-[8.92px] size-[9.459px] top-[4.62px]" data-node-id="422:3028">
            <div className="flex-none rotate-20">
              <div className="relative size-[7.38px]" data-name="Star">
                <div className="absolute inset-[0_2.45%_9.55%_2.45%]">
                  <img alt="" className="block max-w-none size-full" src={imgStar} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[4.473px] items-center justify-center left-[6.15px] top-[12px] w-[11.629px]" data-node-id="422:3029">
            <div className="flex-none rotate-[21.04deg]">
              <div className="h-0 relative w-[12.46px]" data-name="Line">
                <div className="absolute inset-[-0.18px_0_0_0]">
                  <img alt="" className="block max-w-none size-full" src={imgLine} />
                </div>
              </div>
            </div>
          </div>
          <div className="absolute flex h-[6.964px] items-center justify-center left-[4.97px] top-[13.88px] w-[9.836px]" data-node-id="422:3030">
            <div className="flex-none rotate-[21.04deg]">
              <p className="[word-break:break-word] font-['Inter:Regular'] font-normal leading-[normal] not-italic relative text-[#141414] text-[3.23px] whitespace-nowrap">Abc...</p>
            </div>
          </div>
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[147px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:3031" style={{ fontVariationSettings: '"wdth" 100' }}>
        Flashcard
      </p>
      <div className="absolute bg-[#edebff] h-[30px] left-[213px] rounded-[14px] top-[786.5px] w-[64px]" data-node-id="422:3032" data-name="Selected" />
      <div className="absolute left-[233px] overflow-clip size-[24px] top-[789.5px]" data-node-id="422:3033" data-name="Icon / check">
        <div className="absolute h-[24px] left-[0.92px] top-0 w-[22.15px]" data-node-id="422:3034" data-name="Checklist / clipboard">
          <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgChecklistClipboard} />
        </div>
      </div>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[245px] text-[#6158ef] text-[10px] text-center top-[824px] w-[86px]" data-node-id="422:3038" style={{ fontVariationSettings: '"wdth" 100' }}>
        Luyện đề
      </p>
      <p className="-translate-x-1/2 [word-break:break-word] absolute font-['Roboto:Regular'] font-normal leading-[normal] left-[343px] text-[10px] text-[color:var(--color\/text\/muted,#5f6b84)] text-center top-[824px] w-[86px]" data-node-id="422:3039" style={{ fontVariationSettings: '"wdth" 100' }}>
        Nhóm
      </p>
      <div className="absolute left-[331px] size-[24px] top-[789.5px]" data-node-id="422:3040" data-name="Icon / group (Lucide users)">
        <img alt="" className="absolute block inset-0 max-w-none size-full" src={imgIconGroupLucideUsers} />
      </div>
      <p className="[word-break:break-word] absolute font-['Roboto:Bold'] font-bold leading-[normal] left-[24px] text-[#19243e] text-[13px] top-[10px] w-[65px]" data-node-id="422:3042" style={{ fontVariationSettings: '"wdth" 100' }}>
        9:41
      </p>
      <ComponentDanhSachDDaLam className="absolute h-[252px] left-[24px] top-[308px] w-[345px]" />
    </div>
  );
}
SUPER CRITICAL: The generated React+Tailwind code MUST be converted to match the target project's technology stack and styling system.
1. Analyze the target codebase to identify: technology stack, styling approach, component patterns, and design tokens
2. Convert React syntax to the target framework/library
3. Transform all Tailwind classes to the target styling system while preserving exact visual design
4. Follow the project's existing patterns and conventions
DO NOT install any Tailwind as a dependency unless the user instructs you to do so.

Node ids have been added to the code as data attributes, e.g. `data-node-id="1:2"`.
The generated code contains image and SVG URL constants, e.g. const image = `${assetPathPrefix}/<asset file name>`, where assetPathPrefix is declared once at the top of the code and every asset URL interpolates it. These URLs are temporary download sources and expire after 7 days. Download each asset into the project with curl -L, then replace its URL in the generated code with a reference to the downloaded asset. Never use the temporary URLs as runtime image sources.
